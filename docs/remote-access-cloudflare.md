# Truy cập lab on-prem từ xa qua Cloudflare Tunnel

Tài liệu đi kèm [deploy-onprem-vmware.md](deploy-onprem-vmware.md). Nó hướng dẫn cách SSH vào VM, mở Grafana, ArgoCD và chạy `kubectl` từ một mạng khác (ví dụ từ nhà), mà **không cần mở cổng trên router**.

## Mục lục

1. [Cách hoạt động](#1-cách-hoạt-động)
2. [Chuẩn bị](#2-chuẩn-bị)
3. [Tạo tunnel trên Windows](#3-tạo-tunnel-trên-windows)
4. [Cách B: Private network + WARP (khuyến nghị, không cần domain)](#4-cách-b-private-network--warp-khuyến-nghị-không-cần-domain)
5. [Cách A: Public hostname (cần domain)](#5-cách-a-public-hostname-cần-domain)
6. [Kiểm tra kết nối](#6-kiểm-tra-kết-nối)
7. [Bảo mật](#7-bảo-mật)
8. [Xử lý sự cố](#8-xử-lý-sự-cố)

---

## 1. Cách hoạt động

```
Máy ở nhà (WARP)                 Cloudflare                     Laptop Windows (cloudflared)
┌──────────────┐   mã hóa     ┌────────────────┐   kết nối ra  ┌─────────────────────────┐
│ ssh / curl   │────────────► │ Zero Trust     │ ◄──────────── │ service Cloudflared     │
│ 192.168.10.x │              │ xác thực email │               │   └─► VMnet8 → các VM   │
└──────────────┘              └────────────────┘               └─────────────────────────┘
```

- `cloudflared` chạy trên **Windows**, máy chứa VMware, và **chủ động kết nối ra** Cloudflare. Nhờ vậy nó đi xuyên được NAT của router lẫn NAT của VMnet8.
- Cài trên Windows chứ không cài trong VM. Khi đó, một VM tắt thì bạn vẫn vào được VM còn lại, và các node Kubernetes không phải chạy thêm thành phần nào.
- Mục 12.5 của guide chính chỉ dùng được trong cùng mạng LAN. Tài liệu này dùng được ở mọi nơi có Internet.

| | **Cách B: WARP + private network** | **Cách A: Public hostname** |
|---|---|---|
| Cần domain trên Cloudflare | Không | Có |
| Truy cập | Cả dải `192.168.10.0/24` bằng IP, như đang ở trong LAN | Từng dịch vụ: `ssh-cp.<domain>`, `grafana.<domain>` |
| Cài trên máy ở nhà | App **Cloudflare One Client** (WARP) | `cloudflared` |
| Dùng được | SSH, web, `kubectl`, ArgoCD UI, mọi thứ | SSH và các web đã khai báo |

> Nếu laptop Windows hoặc mạng đặt laptop thuộc công ty, hãy hỏi bộ phận IT trước. Tạo tunnel để đi vòng qua tường lửa thường vi phạm chính sách bảo mật.

---

## 2. Chuẩn bị

- Tài khoản Cloudflare. Trong dashboard, vào **Zero Trust → Overview**. Lần đầu, Cloudflare yêu cầu đặt **team name** và chọn gói **Free** (tối đa 50 user, có thể phải khai báo thẻ thanh toán nhưng không trừ tiền). Team name hiện ở khung *Account details*. Ghi lại tên này, vì app WARP sẽ hỏi ở bước đăng nhập.
- Laptop Windows luôn bật và không Sleep (mục 3.1 của guide chính).
- Mạng LAN ở nhà **không được** là `192.168.10.0/24`. Kiểm tra bằng `ipconfig getifaddr en0` trên macOS hoặc `ipconfig` trên Windows. Nếu trùng, phải đổi dải IP của router nhà.

> Giao diện Cloudflare thay đổi thường xuyên. Nếu không thấy mục nào, dùng ô **Quick search (⌘K / Ctrl+K)** ở góc trên bên trái và gõ từ khóa được ghi trong ngoặc ở từng bước.

---

## 3. Tạo tunnel trên Windows

1. Dashboard: **Networking → Tunnels → Create a tunnel** (⌘K: `tunnels`). Chọn kiểu **Cloudflared**, đặt tên `fintech-lab`, rồi bấm **Save tunnel**.
2. Ở màn hình cài connector, chọn **Windows** và copy lệnh `cloudflared.exe service install <TOKEN>`.
3. Trên Windows, mở **PowerShell (Run as Administrator)**:
   ```powershell
   winget install --id Cloudflare.cloudflared -e
   # Đóng rồi mở lại PowerShell (Admin) để nhận PATH mới
   cloudflared.exe service install <TOKEN>
   Get-Service Cloudflared               # Status: Running
   ```
   - Nếu báo `cloudflared service is already installed`, nghĩa là service đã có, đó không phải lỗi.
   - Nếu `winget` vừa nâng cấp `cloudflared`, chạy `Restart-Service Cloudflared`.
4. Xóa lịch sử lệnh có chứa token:
   ```powershell
   Clear-History; Remove-Item (Get-PSReadlineOption).HistorySavePath
   ```
5. Dashboard: trang tunnel `fintech-lab` phải hiện **Status: Healthy**, *Replicas* có 1 dòng mang tên máy Windows, và *Edge Locations* là các điểm gần bạn.

> **Token của tunnel là bí mật.** Ai có token đều chạy được một connector giả mạo và nhận được traffic tới lab của bạn. Đừng dán nó vào chat, ticket hay ảnh chụp màn hình. Nếu lỡ lộ, vào trang tunnel → **Refresh token → Rotate token**, rồi trên Windows chạy `cloudflared.exe service uninstall` và `cloudflared.exe service install <TOKEN-MỚI>`.

---

## 4. Cách B: Private network + WARP (khuyến nghị, không cần domain)

### 4.1 Khai báo dải mạng lab cho tunnel

Trang tunnel `fintech-lab` → khung *Routes* → **Add route** (⌘K: `routes`):
- Loại: **Private network / CIDR**
- CIDR: `192.168.10.0/24`
- Description: `VMware lab VMnet8`
- Virtual network: **default**

Kết quả: chỉ số *Routes* trên trang tunnel chuyển từ 0 thành **1**.

### 4.2 Bật Gateway proxy

**Zero Trust → Traffic controls → Traffic settings** (⌘K: `traffic settings`): bật **Proxy** cho **TCP** và **UDP**.

Thiếu bước này, WARP vẫn báo *Connected* nhưng không chuyển traffic tới IP private, và mọi kết nối tới `192.168.10.x` đều bị timeout.

### 4.3 Cho phép thiết bị của bạn đăng ký

**Zero Trust → Team & Resources → Devices → Device enrollment permissions** (⌘K: `device enrollment`):
1. Bấm **Create new policy**:
   - Policy name: `Allow owner devices`
   - Action: **Allow**
   - Include: Selector **Emails**, Value là email của bạn
2. Quay lại trang *Device enrollment permissions*. Kiểm tra policy đã được gắn vào, nếu chưa thì chọn nó trong ô *Add current policies*.
3. Phần *Authentication*: giữ **Accept all available identity providers**. Phương thức *One-time PIN* (mã gửi qua email) đã có sẵn.
4. Bấm **Save**.

> Chỉ thêm đúng email của bạn. Đừng dùng *Everyone* hay *Emails ending in @gmail.com*, vì như vậy bất kỳ ai cũng đăng ký được thiết bị và vào được lab.

### 4.4 Split Tunnels: chỉ cho traffic tới lab đi qua tunnel

**Zero Trust → Team & Resources → Devices → General profiles → Default** (⌘K: `device profiles`):

Mặc định profile ở chế độ **Exclude IPs and domains**, nghĩa là mọi traffic đi qua Cloudflare, trừ các dải private. Danh sách loại trừ có sẵn `192.168.0.0/16`, chứa luôn mạng lab, nên WARP sẽ **bỏ qua** lab.

1. Bấm **Edit profile settings**, phần **Split Tunnels** → chọn **Include IPs and domains** → **Save profile**.
2. Tab **Split tunnels** (badge lúc này là *Include IPs and domains*, danh sách đang trống) → **Add split tunnel entries**:
   - Type: **IP Address**
   - Value: `192.168.10.0/24`
   - Description: `VMware lab VMnet8`

Với chế độ *Include*, chỉ traffic tới `192.168.10.0/24` đi qua Cloudflare. Internet, router và máy in ở nhà vẫn chạy như bình thường.

> Nếu bắt buộc phải giữ chế độ *Exclude*: xóa `192.168.0.0/16` khỏi danh sách và thêm lại dải LAN nhà (ví dụ `192.168.1.0/24`). Nếu không, máy sẽ mất kết nối tới router nhà.

### 4.5 Cài WARP trên máy ở nhà

**macOS:**
```bash
brew install --cask cloudflare-warp
```
**Windows:** `winget install --id Cloudflare.Warp -e`

1. Mở app. Màn hình *"What would you like to use the client for?"* → chọn **Cloudflare One Client** → **Continue**. **Không** chọn *Private browsing (1.1.1.1)*, vì chế độ đó không gắn với tổ chức của bạn và không vào được lab.
2. Nhập **team name** → trình duyệt mở trang đăng nhập → chọn *One-time PIN* → nhập email → dán mã 6 số nhận được trong email → **Open** app WARP khi trình duyệt hỏi.
3. macOS hỏi **Add VPN Configurations** → **Allow**. Nếu có thông báo *System Extension Blocked*: vào *System Settings → General → Login Items & Extensions → Network Extensions*, rồi bật **Cloudflare WARP**.
4. Bật công tắc sang **Connected**. App phải hiện chữ *Zero Trust*.

> Máy do công ty quản lý (MDM) hoặc đang chạy VPN của công ty có thể chặn WARP hoặc xung đột với nó. Khi gặp lỗi khó hiểu, hãy kiểm tra điều này trước.

### 4.6 Tên miền và `kubectl` trên máy ở nhà

Thêm vào file hosts (`/etc/hosts` trên macOS, `C:\Windows\System32\drivers\etc\hosts` trên Windows):
```
192.168.10.10   k8s-cp-01
192.168.10.11   k8s-worker-01
192.168.10.200  api.fintech.lab grafana.fintech.lab argocd.fintech.lab
```
macOS:
```bash
sudo sh -c 'printf "\n# fintech lab (qua Cloudflare WARP)\n192.168.10.10   k8s-cp-01\n192.168.10.11   k8s-worker-01\n192.168.10.200  api.fintech.lab grafana.fintech.lab argocd.fintech.lab\n" >> /etc/hosts'
```

`kubectl` từ máy ở nhà (kubeconfig trỏ tới `https://k8s-cp-01:6443`, được phân giải nhờ dòng hosts ở trên):
```bash
scp devops@192.168.10.10:~/.kube/config ~/.kube/config-lab
KUBECONFIG=~/.kube/config-lab kubectl get nodes
```

---

## 5. Cách A: Public hostname (cần domain)

Dùng khi đã có domain trên Cloudflare (nameserver đã trỏ về Cloudflare) và chỉ cần SSH hoặc một vài trang web.

1. Trang tunnel `fintech-lab` → **Published application routes** (giao diện cũ gọi là *Public Hostname*), thêm:

   | Hostname | Service | Ghi chú |
   |---|---|---|
   | `ssh-cp.<domain>` | `SSH` → `192.168.10.10:22` | |
   | `ssh-worker.<domain>` | `SSH` → `192.168.10.11:22` | |
   | `grafana.<domain>` | `HTTP` → `192.168.10.200:80` | *HTTP Settings → HTTP Host Header* = `grafana.fintech.lab` để Traefik định tuyến đúng |

2. **Bắt buộc:** vào *Zero Trust → Access controls → Applications → Add an application → Self-hosted*, thêm tất cả hostname ở trên, rồi đặt policy **Allow → Include → Emails →** email của bạn. Nếu không có policy, ai biết hostname cũng truy cập được sshd và Grafana.
3. Trên máy ở nhà, cài `cloudflared` (`brew install cloudflared` hoặc `winget install Cloudflare.cloudflared`), rồi thêm vào `~/.ssh/config`:
   ```
   Host ssh-cp.<domain> ssh-worker.<domain>
     User devops
     ProxyCommand cloudflared access ssh --hostname %h
   ```
4. Kết nối bằng `ssh ssh-cp.<domain>`. Lần đầu trình duyệt sẽ mở trang đăng nhập Cloudflare Access. Grafana thì mở `https://grafana.<domain>`.

---

## 6. Kiểm tra kết nối

Dùng `nc` (netcat) để kiểm tra riêng tầng mạng TCP, trước khi thử `ssh` hay trình duyệt:

```bash
warp-cli status                         # Status update: Connected   (cách B)

nc -vz -G 3 192.168.10.10 22            # SSH cp
nc -vz -G 3 192.168.10.11 22            # SSH worker
nc -vz -G 3 192.168.10.10 6443          # API server (kubectl)
nc -vz -G 3 192.168.10.200 80           # Traefik: api / grafana / argocd

ssh devops@192.168.10.10                # SSH thẳng cổng 22, không cần port forward
curl -H 'Host: api.fintech.lab' http://192.168.10.200/actuator/health
```

| Output của `nc` | Ý nghĩa |
|---|---|
| `succeeded!` | Đường đi máy nhà → Cloudflare → tunnel → Windows → VMnet8 → VM thông suốt |
| `Operation timed out` | Gói tin không tới được VM. Xem mục 8 |
| `Connection refused` | Đã tới được VM, nhưng không có dịch vụ nào nghe ở cổng đó (ví dụ sshd tắt) |

- `ping` dùng ICMP, thường không đi qua WARP. Vì vậy `ping` thất bại **không có nghĩa** là mất kết nối.
- **Kiểm tra traffic thật sự đi qua tunnel:** chạy `warp-cli disconnect` thì `nc` phải timeout, chạy `warp-cli connect` thì `nc` phải thành công. Phép thử này đặc biệt cần khi bạn đang ở cùng LAN với laptop Windows, vì lúc đó còn đường port forward 2210/2211.

---

## 7. Bảo mật

- **Ba thứ cần giữ bí mật:** token của tunnel, mã OTP, và kubeconfig (`~/.kube/config-lab` có toàn quyền admin cluster).
- Chỉ cho phép **đúng email của bạn** đăng ký thiết bị (cách B) và truy cập application (cách A).
- Dù đã có Cloudflare, vẫn nên chỉ cho SSH đăng nhập bằng key: đặt `PasswordAuthentication no` trong `/etc/ssh/sshd_config` trên VM, rồi chạy `sudo systemctl restart ssh`.
- Theo dõi ai đã đăng nhập: *Zero Trust → Insights & Logs* (Access logs, Device logs).
- Muốn ngắt quyền truy cập ngay lập tức: *Team & Resources → Devices* → **Revoke** thiết bị, hoặc tắt service `Cloudflared` trên Windows.

---

## 8. Xử lý sự cố

| Triệu chứng | Nguyên nhân | Cách xử lý |
|---|---|---|
| Tunnel *Down* hoặc *Inactive* | Service `Cloudflared` trên Windows không chạy, Windows đang Sleep | `Get-Service Cloudflared`, `Restart-Service Cloudflared`, tắt Sleep |
| Tunnel *Healthy* nhưng *Routes: 0* | Chưa làm bước 4.1 | Thêm route `192.168.10.0/24` |
| WARP *Connected* nhưng `nc` timeout | Thiếu Proxy TCP (4.2), thiếu route (4.1), hoặc Split Tunnels chưa đúng (4.4) | Kiểm tra lần lượt 4.1 → 4.2 → 4.4. Sau đó chạy `warp-cli disconnect && warp-cli connect` để tải lại cấu hình |
| `warp-cli settings` không có `192.168.10.0/24` | Chưa lưu profile, hoặc máy đang dùng một profile khác *Default* | Kiểm tra *General profiles*, rồi connect lại |
| Đăng nhập WARP báo *"That account does not have access"* | Chưa Save policy enrollment, hoặc email trong rule khác email đăng nhập | Bước 4.3 |
| App WARP không hỏi team name | Đã chọn nhầm *Private browsing (1.1.1.1)* | *Preferences → Account → Login to Cloudflare Zero Trust* |
| Mất kết nối tới router hoặc máy in ở nhà khi bật WARP | Split Tunnels ở chế độ *Exclude* và đã xóa `192.168.0.0/16` | Chuyển sang *Include* (bước 4.4) |
| Vào được IP nhưng không vào được `*.fintech.lab` | Thiếu dòng trong file hosts | Bước 4.6 |
| `kubectl` báo `x509: certificate is valid for …` | Dùng IP thay vì `k8s-cp-01` trong kubeconfig | Giữ `server: https://k8s-cp-01:6443` và thêm dòng hosts |
| `cloudflared access ssh` báo lỗi hoặc bị treo (cách A) | Chưa đăng nhập Access, hoặc thiếu policy cho hostname | Chạy `cloudflared access login https://ssh-cp.<domain>`, kiểm tra Application và policy |
