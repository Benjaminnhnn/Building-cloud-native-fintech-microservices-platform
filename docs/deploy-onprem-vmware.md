# Triển khai Fintech Platform lên Kubernetes on-prem (VMware trên Windows)

Tài liệu này hướng dẫn từng bước dựng một cluster Kubernetes trên máy Windows dùng VMware Workstation, rồi triển khai toàn bộ hệ thống ngân hàng trong repo này lên cluster đó: 7 microservice, PostgreSQL, Kafka, Redis và monitoring.

> **Phạm vi:** đây là môi trường **lab/demo**. Cluster không có HA, nên không dùng để chạy dữ liệu thật. Mục [15](#15-lộ-trình-nâng-cấp-lên-production) liệt kê các việc cần làm để tiến gần production.

---

## Mục lục

1. [Phần cứng và kiến trúc](#1-phần-cứng-và-kiến-trúc)
2. [Khác biệt so với thiết kế AWS trong repo](#2-khác-biệt-so-với-thiết-kế-aws-trong-repo)
3. [Chuẩn bị máy Windows](#3-chuẩn-bị-máy-windows)
4. [Cài VMware và cấu hình mạng](#4-cài-vmware-và-cấu-hình-mạng)
5. [Tạo máy ảo Ubuntu](#5-tạo-máy-ảo-ubuntu)
6. [Chuẩn bị node Kubernetes](#6-chuẩn-bị-node-kubernetes)
7. [Dựng cluster bằng kubeadm](#7-dựng-cluster-bằng-kubeadm)
8. [Cài các add-on nền tảng](#8-cài-các-add-on-nền-tảng)
9. [Tầng dữ liệu: PostgreSQL, Kafka, Redis](#9-tầng-dữ-liệu-postgresql-kafka-redis)
10. [CI: build image bằng Jenkins trên Mac](#10-ci-build-image-bằng-jenkins-trên-mac)
11. [CD: deploy 7 microservice bằng ArgoCD](#11-cd-deploy-7-microservice-bằng-argocd)
12. [Truy cập và kiểm thử](#12-truy-cập-và-kiểm-thử)
13. [Vận hành hằng ngày](#13-vận-hành-hằng-ngày)
14. [Xử lý sự cố](#14-xử-lý-sự-cố)
15. [Lộ trình nâng cấp lên production](#15-lộ-trình-nâng-cấp-lên-production)

---

## 1. Phần cứng và kiến trúc

### 1.1 Máy chủ vật lý

| Thành phần | Thông số | Đánh giá |
|---|---|---|
| CPU | Intel i7-1165G7: 4 core / 8 thread, có VT-x | Đủ dùng. CPU laptop nên có thể bị hạ xung khi nóng |
| RAM | 16 GB | **Điểm nghẽn chính.** Windows giữ khoảng 4 GB, còn khoảng 12 GB cho VM |
| Disk | 932 GB, còn trống khoảng 815 GB | Thoải mái |
| Loại máy | Laptop | Phải chỉnh nguồn điện và sleep để chạy như server |

### 1.2 Sơ đồ triển khai

```
Windows 11 (16 GB) + VMware Workstation Pro
└── VMnet8 (NAT) 192.168.10.0/24, gateway 192.168.10.2
    ├── k8s-cp-01      192.168.10.10   2 vCPU / 4 GB  / 40 GB    control-plane (có chạy workload nhẹ)
    └── k8s-worker-01  192.168.10.11   4 vCPU / 8 GB  / 150 GB   worker (7 service Java, tầng dữ liệu)

    MetalLB pool : 192.168.10.200 - 192.168.10.210
    Pod CIDR     : 10.244.0.0/16
    Service CIDR : 10.96.0.0/12 (mặc định)
    Registry     : ghcr.io (image do Jenkins trên Mac build, ArgoCD deploy)
```

```
                  Windows browser / curl
                           │  http://api.fintech.lab
                           ▼
              MetalLB VIP 192.168.10.200
                           │
                     Traefik Ingress
                           │
   ┌────────────────── namespace: fintech ───────────────────┐
   │ api-gateway ─► user / account / transaction / payment / │
   │                ledger / notification services           │
   └──────────────┬──────────────────────────────────────────┘
                  │
   ┌───────── namespace: fintech-data ─────────┐   ┌── namespace: monitoring ──┐
   │ PostgreSQL (CNPG) │ Kafka (KRaft) │ Redis │   │ Prometheus │ Grafana      │
   └───────────────────────────────────────────┘   └────────────────────────────┘
```

### 1.3 Ngân sách RAM

| Thành phần | RAM ước tính |
|---|---|
| Hệ thống K8s (etcd, apiserver, kubelet ×2, Calico, CoreDNS) | ~2.0 GB |
| MetalLB, Traefik, metrics-server, local-path | ~0.4 GB |
| Monitoring bản nhẹ (Prometheus + Grafana) | ~1.2 GB |
| PostgreSQL (CNPG) + operator | ~0.5 GB |
| Kafka KRaft 1 node | ~0.8 GB |
| Redis | ~0.1 GB |
| 7 service Java × ~450 MB | ~3.2 GB |
| ArgoCD bản tối giản (không dex, notifications) | ~0.6 GB |
| **Tổng** | **~8.8 GB / 12 GB** |

Những thứ **cố ý không cài** để tiết kiệm RAM:

- **ELK:** riêng Elasticsearch đã cần khoảng 2 GB.
- **Jaeger.**
- **Alertmanager.**
- **VM build riêng:** Maven build cần 3–4 GB, nên việc build được chuyển sang Jenkins chạy trên Mac (mục 10).

### 1.4 Quyết định kiến trúc

| Quyết định | Lý do |
|---|---|
| 2 node, cho control-plane chạy workload | Pod tận dụng được cả 12 GB, đồng thời vẫn thực hành được `kubeadm join` và scheduling trên nhiều node |
| CNI là Calico | Helm chart có `NetworkPolicy`, mà Flannel không enforce NetworkPolicy |
| Ingress là Traefik | Dự án ingress-nginx đã ngừng phát triển từ tháng 3/2026. Traefik vẫn đọc được resource `Ingress` của chart |
| LoadBalancer dùng MetalLB (chế độ L2) | Bare-metal không có cloud load balancer |
| Storage dùng local-path-provisioner | Nhẹ nhất. Đổi lại, dữ liệu gắn chặt vào node (xem mục 15) |
| PostgreSQL dùng CloudNativePG | Operator nhẹ, tự tạo database và secret |
| Kafka dùng StatefulSet thuần (KRaft) | Strimzi tốn thêm khoảng 700 MB cho operator, quá đắt với 16 GB RAM |
| Registry là GHCR | Không tốn RAM của laptop, và đúng quy trình CI/CD |
| CI là Jenkins trên Mac, CD là ArgoCD | Build Maven nặng chạy ngoài cluster. ArgoCD deploy theo Git (GitOps), lần lượt từng service để không cạn RAM |

---

## 2. Khác biệt so với thiết kế AWS trong repo

Repo được viết cho AWS (EKS, ECR, ALB, RDS, MSK, ElastiCache). Bảng dưới liệt kê những gì phải thay khi chạy on-prem và hậu quả nếu bỏ qua:

| Repo đang dùng | File | On-prem thay bằng | Bỏ qua thì sao |
|---|---|---|---|
| Image trên ECR | `infrastructure/helm/values/*.yaml` | GHCR và `imagePullSecrets` | Pod báo `ImagePullBackOff` |
| `ingress.className: alb` | `values/api-gateway.yaml` | `traefik` | Không truy cập được từ ngoài cluster |
| `serviceMonitor.enabled: true` | `fintech-service/values.yaml` | Cài kube-prometheus-stack **trước** app | `helm install` lỗi `no matches for kind "ServiceMonitor"` |
| HPA tối thiểu 2 replica, PDB | `fintech-service/values.yaml` | 1 replica, tắt HPA và PDB | Thiếu RAM, pod bị `Pending` |
| `REDIS_HOST: redis-master`, `kafka:9092` | `values/*.yaml` | DNS nội bộ của tầng dữ liệu on-prem | Service không kết nối được |
| `probes.initialDelaySeconds: 30` | `fintech-service/values.yaml` | 120 | JVM khởi động chậm trên VM nên liveness probe kill pod, gây CrashLoop |
| `transaction-service` dùng Redis nhưng không khai báo password | `services/transaction-service/.../application.yml` | Env `SPRING_DATA_REDIS_PASSWORD` | Lỗi `NOAUTH` khi kiểm tra idempotency |
| Tên biến DB khác nhau giữa các service | `application.yml` | Secret khai báo đủ `DB_USER`, `DB_USERNAME`, `DB_PASS`, `DB_PASSWORD` | Lỗi xác thực DB |
| RDS, MSK, ElastiCache (Terraform) | `infrastructure/terraform` | CNPG, Kafka StatefulSet, Redis StatefulSet | Không có tầng dữ liệu |

Tất cả các thay đổi này nằm trong file values **riêng cho on-prem** (mục 11). Values gốc dành cho AWS được giữ nguyên.

---

## 3. Chuẩn bị máy Windows

### 3.1 Biến laptop thành "server"

1. **Nguồn điện:** cắm sạc thường xuyên. Vào *Settings → System → Power*:
   - *Power mode* chọn **Best performance**.
   - *Screen and sleep*: khi cắm điện, đặt sleep là **Never**.
2. **Gập màn hình không sleep:** vào *Control Panel → Hardware and Sound → Power Options → Choose what closing the lid does*, và với chế độ *Plugged in* chọn **Do nothing**.
3. **Windows Update:** vào *Settings → Windows Update*. Đặt *Active hours* trùng giờ bạn làm lab, hoặc chọn *Pause updates* để máy không tự reboot khi cluster đang chạy.
4. **Giải phóng RAM:** trong *Task Manager → Startup apps*, tắt Teams, OneDrive, Spotify và các ứng dụng chạy nền không cần thiết.

### 3.2 Tắt Hyper-V và VBS để VMware chạy với tốc độ native

Khi Hyper-V hoặc VBS đang bật, VMware phải chạy trên Windows Hypervisor Platform và chậm đi đáng kể.

1. Vào *Windows Security → Device security → Core isolation* và **tắt Memory integrity**.
2. Mở PowerShell bằng quyền **Administrator** và chạy:
   ```powershell
   bcdedit /set hypervisorlaunchtype off
   Disable-WindowsOptionalFeature -Online -FeatureName Microsoft-Hyper-V-All -NoRestart
   Disable-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform -NoRestart
   Disable-WindowsOptionalFeature -Online -FeatureName HypervisorPlatform -NoRestart
   ```
3. Reboot máy.

> Sau bước này, WSL2 và Docker Desktop sẽ không chạy được. Server lab không cần hai thứ này.

### 3.3 Kiểm tra ảo hóa phần cứng

Mở *Task Manager → Performance → CPU* và kiểm tra dòng **Virtualization: Enabled**. Nếu đang Disabled, vào BIOS bật **Intel VT-x** (thường nằm trong mục *Advanced → CPU Configuration*).

---

## 4. Cài VMware và cấu hình mạng

### 4.1 Cài đặt

1. Tải và cài **VMware Workstation Pro** (miễn phí cho mục đích cá nhân) từ trang Broadcom.
2. Tải ISO **Ubuntu Server 24.04 LTS** từ `https://ubuntu.com/download/server`.

### 4.2 Giữ RAM của VM nằm trong RAM thật

Vào *Edit → Preferences → Memory* và chọn **"Fit all virtual machine memory into reserved host RAM"**.

Tùy chọn này ngăn Windows swap RAM của VM xuống đĩa. Nếu bị swap, etcd sẽ timeout và cluster chập chờn rất khó debug.

### 4.3 Cấu hình mạng VMnet8 (NAT)

Mở *Edit → Virtual Network Editor → Change Settings* (cần quyền Admin), chọn **VMnet8** và đặt:

| Thuộc tính | Giá trị |
|---|---|
| Type | NAT |
| Subnet IP | `192.168.10.0` |
| Subnet mask | `255.255.255.0` |
| Use local DHCP service | **Bỏ tick** (ta dùng IP tĩnh) |
| NAT Settings → Gateway IP | `192.168.10.2` |

Bấm **Apply**. Windows sẽ có card mạng `VMware Network Adapter VMnet8` với IP `192.168.10.1`. Nhờ card này, Windows truy cập được trực tiếp VIP của MetalLB.

---

## 5. Tạo máy ảo Ubuntu

### 5.1 Tạo VM đầu tiên `k8s-cp-01`

Trong *File → New Virtual Machine → Custom*:

> Ở màn hình *Guest Operating System Installation*, chọn **"I will install the operating system later"**. Nếu chọn file ISO ngay tại bước này, VMware sẽ tự bật **Easy Install**. Easy Install tự tạo user, bỏ qua các lựa chọn cài đặt (OpenSSH, ổ đĩa) và hay bị treo với ISO Ubuntu Server. File ISO sẽ được gắn sau, ở bước *Customize Hardware*.

| Thiết lập | Giá trị |
|---|---|
| Guest OS | Linux, Ubuntu 64-bit |
| Tên VM | `k8s-cp-01` |
| Processors | 1 processor × 2 cores |
| Memory | 4096 MB (control-plane dưới 4 GB sẽ bị quá tải, xem mục 14) |
| Network | NAT (VMnet8) |
| Disk | 40 GB, *Store virtual disk as a single file* |

Ở màn hình cuối, bấm **Customize Hardware**:

- **New CD/DVD:** chọn *Use ISO image file* và trỏ tới file ISO Ubuntu Server 24.04. Đảm bảo đã tick *Connect at power on*.
- **Gỡ các thiết bị không cần:** Sound Card, Printer và USB Controller, để tiết kiệm tài nguyên.

Sau đó bấm **Close → Finish → Power on this virtual machine**.

Khi cài Ubuntu Server:

| Màn hình | Chọn |
|---|---|
| Language / Keyboard | English, English (US) |
| Installer update | *Continue without updating* |
| Type of install | **Ubuntu Server** |
| **Network** | Chọn card `ens33` → *Edit IPv4* → **Manual**: Subnet `192.168.10.0/24`, Address `192.168.10.10`, Gateway `192.168.10.2`, Name servers `192.168.10.2,8.8.8.8` |
| Proxy | Để trống |
| Mirror | Nên dùng `http://vn.archive.ubuntu.com/ubuntu` cho nhanh |
| **Storage** | *Use an entire disk*, **bỏ tick LVM**. Swap sẽ được tắt ở mục 6 |
| Profile | Server name **`k8s-cp-01`**, username **`devops`** |
| Ubuntu Pro | *Skip for now* |
| **SSH** | **Tick "Install OpenSSH server"** |
| Featured snaps | Không chọn gì |
| Updating system | Có thể chọn *Cancel update and reboot* để không phải chờ. Sẽ cập nhật bằng `apt` sau |

> Nếu file ISO là bản **Ubuntu 26.04** (log hiện `resolute`, kernel 7.x), bạn vẫn dùng được bình thường. Riêng phần cấu hình containerd ở mục 6.2 cần kiểm tra kỹ hơn.

### 5.2 Kiểm tra sau khi cài

Trình cài đã đặt IP tĩnh và hostname, cấu hình nằm trong `/etc/netplan/50-cloud-init.yaml`. Sau khi reboot, chỉ cần kiểm tra:

```bash
hostname                     # k8s-cp-01
ip -4 a show ens33           # inet 192.168.10.10/24
ip route                     # default via 192.168.10.2
cat /etc/netplan/*.yaml      # cấu hình mà trình cài đã ghi
ping -c 2 192.168.10.2       # thông gateway
ping -c 2 google.com         # thông Internet và DNS

sudo apt update && sudo apt full-upgrade -y
sudo reboot
```

Từ Windows Terminal, kiểm tra SSH bằng lệnh `ssh devops@192.168.10.10`. Từ đây trở đi, mọi thao tác đều làm qua SSH.

### 5.3 Tạo VM thứ hai `k8s-worker-01`

1. Tắt hẳn `k8s-cp-01`. VMware chỉ cho clone VM ở trạng thái **Powered Off**. Nếu VM đang *Suspended*, wizard sẽ báo *"You cannot make a clone of a virtual machine or snapshot that is powered on or suspended"*.
   - Nếu VM đang *Suspended*, bấm **Resume this virtual machine** trước.
   - Chờ các lệnh `apt` chạy xong và quay về dấu nhắc, rồi tắt VM từ bên trong Ubuntu:
     ```bash
     sudo shutdown -h now
     ```
   - Chờ VMware hiện trạng thái **Powered Off**. Đừng dùng nút *Power Off* (giống rút điện, dễ hỏng dữ liệu) hay *Suspend* trên thanh công cụ.
2. Trong *Edit virtual machine settings → CD/DVD (SATA)*, bỏ tick **Connect at power on** để bản clone không mang theo file ISO cài đặt.
3. Chọn *VM → Manage → Clone → The current state in the virtual machine → Create a full clone* và đặt tên `k8s-worker-01`.
4. Trong *VM Settings* của bản clone:
   - Đặt **4 cores** và **8192 MB** RAM.
   - Ở *Network Adapter → Advanced → MAC Address*, bấm **Generate** để có MAC mới.
   - Trong *Hard Disk → Expand*, tăng lên **150 GB**.
5. Khởi động bản clone và chạy:
   ```bash
   # mở rộng partition root theo disk mới
   sudo apt install -y cloud-guest-utils
   sudo growpart /dev/sda 2 && sudo resize2fs /dev/sda2     # kiểm tra số partition bằng lsblk trước

   # đổi danh tính máy
   sudo rm /etc/machine-id && sudo systemd-machine-id-setup
   sudo rm /etc/ssh/ssh_host_* && sudo dpkg-reconfigure openssh-server
   sudo hostnamectl set-hostname k8s-worker-01
   # sửa IP trong file netplan, dù file do trình cài hay do mục 5.2 tạo ra
   ls /etc/netplan/
   sudo sed -i 's|192.168.10.10/24|192.168.10.11/24|' /etc/netplan/*.yaml
   sudo grep -r 192.168.10 /etc/netplan/ # phải thấy 192.168.10.11/24 (file netplan chỉ root đọc được)
   sudo netplan apply
   sudo reboot
   ```
6. Khởi động lại `k8s-cp-01` và kiểm tra từ đó: `ping 192.168.10.11`.

---

## 6. Chuẩn bị node Kubernetes

> Chạy **toàn bộ mục này trên CẢ 2 node**.

### 6.1 Hostname, swap và kernel

```bash
cat <<'EOF' | sudo tee -a /etc/hosts
192.168.10.10 k8s-cp-01
192.168.10.11 k8s-worker-01
EOF

# Tắt swap (kubelet yêu cầu)
sudo swapoff -a
sudo sed -i '/\sswap\s/ s/^/#/' /etc/fstab
sudo rm -f /swap.img

# Kernel modules
cat <<'EOF' | sudo tee /etc/modules-load.d/k8s.conf
overlay
br_netfilter
EOF
sudo modprobe overlay
sudo modprobe br_netfilter

# sysctl
cat <<'EOF' | sudo tee /etc/sysctl.d/k8s.conf
net.bridge.bridge-nf-call-iptables  = 1
net.bridge.bridge-nf-call-ip6tables = 1
net.ipv4.ip_forward                 = 1
EOF
sudo sysctl --system

# Đồng bộ thời gian (etcd nhạy với lệch giờ)
sudo timedatectl set-timezone Asia/Ho_Chi_Minh
sudo timedatectl set-ntp true
```

### 6.2 containerd

```bash
sudo apt update
sudo apt install -y containerd apt-transport-https ca-certificates curl gpg
sudo mkdir -p /etc/containerd
containerd config default | sudo tee /etc/containerd/config.toml >/dev/null
sudo sed -i 's/SystemdCgroup = false/SystemdCgroup = true/' /etc/containerd/config.toml
sudo systemctl restart containerd
sudo systemctl enable containerd
grep SystemdCgroup /etc/containerd/config.toml     # phải là true
```

### 6.3 kubeadm, kubelet, kubectl

```bash
K8S=v1.34    # đổi thành minor version stable mới nhất tại https://kubernetes.io/releases/
sudo mkdir -p /etc/apt/keyrings
curl -fsSL https://pkgs.k8s.io/core:/stable:/$K8S/deb/Release.key \
  | sudo gpg --dearmor -o /etc/apt/keyrings/kubernetes.gpg
echo "deb [signed-by=/etc/apt/keyrings/kubernetes.gpg] https://pkgs.k8s.io/core:/stable:/$K8S/deb/ /" \
  | sudo tee /etc/apt/sources.list.d/kubernetes.list
sudo apt update
sudo apt install -y kubelet kubeadm kubectl
sudo apt-mark hold kubelet kubeadm kubectl
sudo systemctl enable kubelet
```

### 6.4 Snapshot

Tắt cả 2 VM, chọn *VM → Snapshot → Take Snapshot* và đặt tên `node-prepared`. Nếu các bước sau hỏng, bạn rollback về đây trong vài giây.

---

## 7. Dựng cluster bằng kubeadm

### 7.1 Khởi tạo control-plane (trên `k8s-cp-01`)

```bash
sudo kubeadm init \
  --apiserver-advertise-address=192.168.10.10 \
  --control-plane-endpoint=k8s-cp-01 \
  --pod-network-cidr=10.244.0.0/16

mkdir -p $HOME/.kube
sudo cp /etc/kubernetes/admin.conf $HOME/.kube/config
sudo chown $(id -u):$(id -g) $HOME/.kube/config
```

> ⚠️ **Không** dùng pod CIDR `192.168.0.0/16`, giá trị mặc định của Calico. Dải này chồng lên mạng VM `192.168.10.0/24` và gây lỗi routing.

> Nếu thấy cảnh báo sandbox image (`pause`) lệch version, có thể bỏ qua. Cảnh báo này không ảnh hưởng hoạt động.

### 7.2 Join worker (trên `k8s-worker-01`)

Copy lệnh `kubeadm join ...` mà bước 7.1 in ra, rồi chạy bằng `sudo`:

```bash
sudo kubeadm join k8s-cp-01:6443 --token <token> --discovery-token-ca-cert-hash sha256:<hash>
```

Token chỉ có hạn 24 giờ. Nếu hết hạn, tạo lệnh join mới trên cp-01 bằng `kubeadm token create --print-join-command`.

### 7.3 Cài CNI Calico (trên `k8s-cp-01`)

```bash
CALICO=v3.29.1   # kiểm tra bản mới nhất tại https://github.com/projectcalico/calico/releases
kubectl create -f https://raw.githubusercontent.com/projectcalico/calico/$CALICO/manifests/tigera-operator.yaml
curl -sO https://raw.githubusercontent.com/projectcalico/calico/$CALICO/manifests/custom-resources.yaml
sed -i 's|192.168.0.0/16|10.244.0.0/16|' custom-resources.yaml
kubectl create -f custom-resources.yaml

kubectl get pods -n calico-system -w     # chờ tất cả Running
kubectl get nodes -o wide                # cả 2 node phải Ready
```

### 7.4 Cho control-plane chạy workload (trên `k8s-cp-01`, chỉ làm trong lab)

```bash
kubectl taint nodes k8s-cp-01 node-role.kubernetes.io/control-plane:NoSchedule-
```

### 7.5 Cài Helm (trên `k8s-cp-01`)

```bash
curl -fsSL https://raw.githubusercontent.com/helm/helm/main/scripts/get-helm-3 | bash
helm version
```

### 7.6 (Tùy chọn) Dùng kubectl từ Windows

```powershell
winget install -e --id Kubernetes.kubectl
mkdir $HOME\.kube
scp devops@192.168.10.10:~/.kube/config $HOME\.kube\config
kubectl get nodes
```

### 7.7 Dành RAM cho hệ thống (kubelet reserved và eviction)

Mặc định kubelet không giữ lại RAM nào cho hệ điều hành, kubelet và containerd, và chỉ evict Pod khi RAM trống dưới **100Mi**. Trên node nhỏ, mức đó đã quá muộn: máy không có swap nên rơi vào *page-cache thrashing* (đọc lại file từ đĩa liên tục), kéo theo etcd và kube-apiserver timeout (xem mục 14).

Mỗi node có hai con số (`kubectl describe node <node>`):
```
Allocatable = Capacity − systemReserved − kubeReserved − evictionHard
```
Scheduler chỉ xếp Pod trong phần **Allocatable**.

| Tham số | Dành cho | Giá trị cho lab |
|---|---|---|
| `systemReserved` | Hệ điều hành: systemd, sshd, journald | 300Mi, 200m CPU |
| `kubeReserved` | kubelet, containerd | 400Mi, 200m CPU |
| `evictionHard.memory.available` | RAM trống tối thiểu. Thấp hơn mức này, kubelet **chủ động evict Pod** (BestEffort trước, rồi Burstable vượt `requests`) | 300Mi |

> `kube-apiserver` và `etcd` là static Pod nên **không** nằm trong `kubeReserved`. Chúng được bảo vệ nhờ đủ RAM (cp 4 GB) và nhờ các Pod khác bị evict trước. Static Pod của control-plane có độ ưu tiên `system-node-critical` nên bị evict sau cùng.

Cấu hình kubelet của kubeadm được lưu trong ConfigMap `kubelet-config`. Sửa ConfigMap rồi để từng node tải về, như vậy thiết lập **không bị mất khi `kubeadm upgrade`**.

**Trên `k8s-cp-01`**, sửa ConfigMap dùng chung:
```bash
kubectl get cm kubelet-config -n kube-system -o jsonpath='{.data.kubelet}' > /tmp/kubelet.yaml
cp /tmp/kubelet.yaml ~/kubelet-config.bak.yaml

# Nếu lệnh này in ra dòng nào, hãy sửa trực tiếp khóa đó trong /tmp/kubelet.yaml thay vì thêm mới
grep -n -E '^(systemReserved|kubeReserved|evictionHard):' /tmp/kubelet.yaml

cat >> /tmp/kubelet.yaml <<'EOF'
systemReserved:
  memory: 300Mi
  cpu: 200m
kubeReserved:
  memory: 400Mi
  cpu: 200m
evictionHard:
  memory.available: 300Mi
  nodefs.available: "10%"
  imagefs.available: "15%"
EOF

kubectl create cm kubelet-config -n kube-system --from-file=kubelet=/tmp/kubelet.yaml \
  --dry-run=client -o yaml | kubectl apply -f -
```

**Trên từng node** (`k8s-cp-01` trước, rồi `k8s-worker-01`), tải cấu hình về và khởi động lại kubelet:
```bash
sudo kubeadm upgrade node phase kubelet-config      # ghi đè /var/lib/kubelet/config.yaml từ ConfigMap
grep -A2 -E '^(systemReserved|kubeReserved):' /var/lib/kubelet/config.yaml
sudo systemctl restart kubelet && systemctl is-active kubelet
```

**Kiểm tra:**
```bash
kubectl get nodes                                                     # 2 node Ready
kubectl describe node k8s-cp-01     | grep -A6 -E '^(Capacity|Allocatable)'
kubectl describe node k8s-worker-01 | grep -A6 -E '^(Capacity|Allocatable)'
# memory Allocatable ≈ Capacity − 1000Mi (300 + 400 + 300)
```

- Restart kubelet **không** restart các Pod đang chạy.
- Mỗi node mất khoảng 1 GB có thể cấp cho Pod. Worker 8 GB còn khoảng 7 GB Allocatable, vẫn đủ cho ngân sách ở mục 1.3. Nếu tổng `requests` vượt Allocatable mới, chỉ Pod **tạo mới** bị `Pending`.
- Nếu kubelet không lên (`systemctl is-active` báo `failed`): xem `journalctl -u kubelet -n 30`, sửa `/tmp/kubelet.yaml`, rồi chạy lại cả hai khối lệnh. Muốn quay lại cấu hình cũ, dùng `~/kubelet-config.bak.yaml` ở bước `kubectl create cm`.

---

## 8. Cài các add-on nền tảng

> Chạy trên `k8s-cp-01` và **cài đúng thứ tự** dưới đây.

### 8.1 StorageClass mặc định

```bash
kubectl apply -f https://raw.githubusercontent.com/rancher/local-path-provisioner/v0.0.30/deploy/local-path-storage.yaml
kubectl patch storageclass local-path \
  -p '{"metadata":{"annotations":{"storageclass.kubernetes.io/is-default-class":"true"}}}'
kubectl get sc     # local-path (default)
```

### 8.2 metrics-server

```bash
helm repo add metrics-server https://kubernetes-sigs.github.io/metrics-server/
helm install metrics-server metrics-server/metrics-server -n kube-system \
  --set 'args={--kubelet-insecure-tls}'
kubectl top nodes     # đợi khoảng 1 phút rồi mới có số liệu
```

### 8.3 MetalLB

```bash
helm repo add metallb https://metallb.github.io/metallb
# Lab chỉ dùng chế độ L2, nên tắt FRR (BGP). Pod FRR chạy trên mọi node và tốn RAM vô ích.
helm install metallb metallb/metallb -n metallb-system --create-namespace --wait \
  --set frrk8s.enabled=false --set speaker.frr.enabled=false

cat <<'EOF' | kubectl apply -f -
apiVersion: metallb.io/v1beta1
kind: IPAddressPool
metadata:
  name: lab-pool
  namespace: metallb-system
spec:
  addresses: ["192.168.10.200-192.168.10.210"]
---
apiVersion: metallb.io/v1beta1
kind: L2Advertisement
metadata:
  name: lab-l2
  namespace: metallb-system
EOF
```

### 8.4 Traefik (Ingress controller)

```bash
helm repo add traefik https://traefik.github.io/charts
helm install traefik traefik/traefik -n traefik --create-namespace \
  --set service.spec.loadBalancerIP=192.168.10.200
kubectl get svc -n traefik     # EXTERNAL-IP = 192.168.10.200
kubectl get ingressclass       # có "traefik"
```

### 8.5 Monitoring bản nhẹ

Bước này **bắt buộc phải xong trước khi deploy app**, vì Helm chart của app tạo `ServiceMonitor` và cần CRD của Prometheus Operator.

```bash
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm install monitoring prometheus-community/kube-prometheus-stack -n monitoring --create-namespace \
  --set alertmanager.enabled=false \
  --set prometheus.prometheusSpec.retention=2d \
  --set prometheus.prometheusSpec.resources.requests.memory=512Mi \
  --set prometheus.prometheusSpec.resources.limits.memory=1Gi \
  --set prometheus.prometheusSpec.serviceMonitorSelectorNilUsesHelmValues=false \
  --set grafana.adminPassword='DoiMatKhauNay!' \
  --set grafana.ingress.enabled=true \
  --set grafana.ingress.ingressClassName=traefik \
  --set 'grafana.ingress.hosts={grafana.fintech.lab}'
```

`serviceMonitorSelectorNilUsesHelmValues=false` cho phép Prometheus scrape **mọi** ServiceMonitor, kể cả những cái không có label `release: monitoring`. Chart `fintech-service` không gắn label này.

### 8.6 CloudNativePG operator

```bash
helm repo add cnpg https://cloudnative-pg.github.io/charts
helm install cnpg cnpg/cloudnative-pg -n cnpg-system --create-namespace --wait
```

### 8.7 Kiểm tra

```bash
kubectl get pods -A
kubectl top nodes
```
Tất cả pod phải ở trạng thái `Running`. RAM đã dùng lúc này vào khoảng 3.5–4 GB.

---

## 9. Tầng dữ liệu: PostgreSQL, Kafka, Redis

> Chạy toàn bộ mục này trên `k8s-cp-01`. Phải làm xong mục 8 trước, nhất là **8.1** (StorageClass để cấp PVC) và **8.6** (operator CloudNativePG).

### 9.1 Tạo namespace và mật khẩu Redis

```bash
# Dạng "dry-run | apply" chạy lại nhiều lần không báo lỗi nếu namespace đã có
kubectl create namespace fintech-data --dry-run=client -o yaml | kubectl apply -f -
kubectl create namespace fintech      --dry-run=client -o yaml | kubectl apply -f -

REDIS_PASS=$(openssl rand -base64 24 | tr -d '/+=')
kubectl create secret generic redis -n fintech-data --from-literal=password="$REDIS_PASS"
echo "$REDIS_PASS"     # lưu lại vào password manager
```

### 9.2 Manifest tầng dữ liệu

Trên `k8s-cp-01`, tạo file `~/data-layer.yaml` (ví dụ `nano ~/data-layer.yaml`, dán nội dung sau rồi lưu bằng `Ctrl+O`, `Enter`, `Ctrl+X`):

```yaml
# ---------------- PostgreSQL (CloudNativePG) ----------------
# Thay cho scripts/init-db.sql: tạo đủ 6 database
apiVersion: postgresql.cnpg.io/v1
kind: Cluster
metadata:
  name: pg
  namespace: fintech-data
spec:
  instances: 1
  storage:
    size: 20Gi
  resources:
    requests: { memory: 256Mi }
    limits:   { memory: 512Mi }
  postgresql:
    parameters:
      shared_buffers: "128MB"
      max_connections: "100"
  bootstrap:
    initdb:
      database: fintech_user
      owner: fintech
      postInitSQL:
        - CREATE DATABASE fintech_account OWNER fintech;
        - CREATE DATABASE fintech_transaction OWNER fintech;
        - CREATE DATABASE fintech_payment OWNER fintech;
        - CREATE DATABASE fintech_notification OWNER fintech;
        - CREATE DATABASE fintech_ledger OWNER fintech;
---
# ---------------- Kafka (KRaft, 1 node) ----------------
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: kafka
  namespace: fintech-data
spec:
  serviceName: kafka
  replicas: 1
  selector:
    matchLabels: { app: kafka }
  template:
    metadata:
      labels: { app: kafka }
    spec:
      # BẮT BUỘC: tránh K8s inject biến KAFKA_PORT=tcp://... làm hỏng config của image Kafka
      enableServiceLinks: false
      securityContext:
        fsGroup: 1000
      containers:
        - name: kafka
          image: apache/kafka:3.9.0
          ports:
            - containerPort: 9092
          env:
            - { name: CLUSTER_ID, value: "5L6g3nShT-eMCtK--X86sw" }
            - { name: KAFKA_NODE_ID, value: "1" }
            - { name: KAFKA_PROCESS_ROLES, value: "broker,controller" }
            - { name: KAFKA_LISTENERS, value: "PLAINTEXT://:9092,CONTROLLER://:9093" }
            - { name: KAFKA_ADVERTISED_LISTENERS, value: "PLAINTEXT://kafka.fintech-data.svc.cluster.local:9092" }
            - { name: KAFKA_CONTROLLER_LISTENER_NAMES, value: "CONTROLLER" }
            - { name: KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, value: "CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT" }
            - { name: KAFKA_CONTROLLER_QUORUM_VOTERS, value: "1@localhost:9093" }
            - { name: KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR, value: "1" }
            - { name: KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR, value: "1" }
            - { name: KAFKA_TRANSACTION_STATE_LOG_MIN_ISR, value: "1" }
            - { name: KAFKA_AUTO_CREATE_TOPICS_ENABLE, value: "true" }
            - { name: KAFKA_LOG_DIRS, value: "/var/lib/kafka/data" }
            - { name: KAFKA_HEAP_OPTS, value: "-Xms512m -Xmx512m" }
          resources:
            requests: { memory: 768Mi, cpu: 100m }
            limits:   { memory: 1Gi }
          readinessProbe:
            tcpSocket: { port: 9092 }
            initialDelaySeconds: 20
            periodSeconds: 10
          volumeMounts:
            - { name: data, mountPath: /var/lib/kafka/data }
  volumeClaimTemplates:
    - metadata:
        name: data
      spec:
        accessModes: [ReadWriteOnce]
        resources:
          requests: { storage: 10Gi }
---
apiVersion: v1
kind: Service
metadata:
  name: kafka
  namespace: fintech-data
spec:
  selector: { app: kafka }
  ports:
    - { name: kafka, port: 9092 }
---
# ---------------- Redis ----------------
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: redis
  namespace: fintech-data
spec:
  serviceName: redis
  replicas: 1
  selector:
    matchLabels: { app: redis }
  template:
    metadata:
      labels: { app: redis }
    spec:
      containers:
        - name: redis
          image: redis:7-alpine
          args: ["--appendonly", "yes", "--maxmemory", "100mb", "--requirepass", "$(REDIS_PASSWORD)"]
          env:
            - name: REDIS_PASSWORD
              valueFrom:
                secretKeyRef: { name: redis, key: password }
          ports:
            - containerPort: 6379
          resources:
            requests: { memory: 64Mi, cpu: 50m }
            limits:   { memory: 160Mi }
          volumeMounts:
            - { name: data, mountPath: /data }
  volumeClaimTemplates:
    - metadata:
        name: data
      spec:
        accessModes: [ReadWriteOnce]
        resources:
          requests: { storage: 2Gi }
---
apiVersion: v1
kind: Service
metadata:
  name: redis
  namespace: fintech-data
spec:
  selector: { app: redis }
  ports:
    - { name: redis, port: 6379 }
```

```bash
kubectl apply -f data-layer.yaml
kubectl get pods -n fintech-data -w     # chờ pg-1, kafka-0, redis-0 đều Running/Ready
```

### 9.3 Kiểm tra tầng dữ liệu

```bash
# PostgreSQL: phải thấy đủ 6 database fintech_*
kubectl exec -n fintech-data pg-1 -c postgres -- psql -U postgres -lqt | cut -d'|' -f1 | grep fintech

# Kafka: lệnh chạy được, không báo lỗi
kubectl exec -n fintech-data kafka-0 -- /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# Redis: phải trả về PONG
kubectl exec -n fintech-data redis-0 -- sh -c 'redis-cli -a "$REDIS_PASSWORD" --no-auth-warning ping'
```

### 9.4 Secret cho ứng dụng

Helm chart tham chiếu Secret tên `fintech-platform-secrets` (xem `existingSecret` trong `fintech-service/values.yaml`). Các service đặt tên biến DB không thống nhất, nên Secret khai báo đủ mọi biến thể:

```bash
PGUSER=$(kubectl get secret pg-app -n fintech-data -o jsonpath='{.data.username}' | base64 -d)
PGPASS=$(kubectl get secret pg-app -n fintech-data -o jsonpath='{.data.password}' | base64 -d)
REDIS_PASS=$(kubectl get secret redis -n fintech-data -o jsonpath='{.data.password}' | base64 -d)

kubectl create secret generic fintech-platform-secrets -n fintech \
  --from-literal=DB_USER="$PGUSER" \
  --from-literal=DB_USERNAME="$PGUSER" \
  --from-literal=DB_PASS="$PGPASS" \
  --from-literal=DB_PASSWORD="$PGPASS" \
  --from-literal=REDIS_PASSWORD="$REDIS_PASS" \
  --from-literal=SPRING_DATA_REDIS_PASSWORD="$REDIS_PASS" \
  --from-literal=JWT_SECRET="$(openssl rand -base64 48)"
```

`SPRING_DATA_REDIS_PASSWORD` được Spring Boot tự map vào `spring.data.redis.password` (relaxed binding). Biến này sửa lỗi `transaction-service` không khai báo password Redis mà không phải đụng vào code.

---

## 10. CI: build image bằng Jenkins trên Mac

Laptop Windows không đủ RAM để vừa chạy cluster vừa build Maven 7 service, nên việc build chạy trên **Jenkins trên Mac**. Sau đó **ArgoCD** trong cluster deploy theo Git (mục 11).

### 10.1 Kiến trúc CI/CD

```
 Mac (16 GB)                                   GitHub                         Cluster (VMware)
┌──────────────────────────┐   poll 2 phút   ┌────────────┐   pull Git 3 phút  ┌───────────────────────┐
│ Jenkins + dind (Docker)  │◄──────────────── │ repo main  │ ─────────────────► │ ArgoCD (ns argocd)    │
│ 1. mvn verify            │                  │            │                    │  RollingSync: lần lượt │
│ 2. buildx linux/amd64    │── push image ──► │ GHCR       │ ◄── containerd ─── │  từng service          │
│ 3. commit tag GitOps     │── git push ────► │ values/... │      pull image    │ 7 service (ns fintech)│
└──────────────────────────┘                  └────────────┘                    └───────────────────────┘
```

| Thành phần | Chạy ở đâu | RAM |
|---|---|---|
| Jenkins controller + dind | Mac | ~1 GB lúc rảnh, 3–5 GB khi build Maven |
| ArgoCD (đã tắt dex, notifications) | Cluster | ~0.5–0.8 GB, có `limits` |

**ArgoCD không kéo image.** Nó chỉ đọc Git rồi apply manifest, còn containerd trên node mới là thứ pull image từ GHCR.

**Các file trong repo:**

| File | Vai trò |
|---|---|
| [`ci-cd/jenkins/docker-compose.yml`](../ci-cd/jenkins/docker-compose.yml), [`Dockerfile`](../ci-cd/jenkins/Dockerfile), [`plugins.txt`](../ci-cd/jenkins/plugins.txt) | Chạy Jenkins trên Mac |
| [`ci-cd/jenkins/Jenkinsfile`](../ci-cd/jenkins/Jenkinsfile) | Pipeline: phát hiện service thay đổi → test → build và push → cập nhật tag |
| [`infrastructure/helm/values/onprem/`](../infrastructure/helm/values/onprem/) | Values on-prem (`common.yaml`, `api-gateway.yaml`) và `images/<service>.yaml` do Jenkins ghi tag |
| [`ci-cd/argocd/onprem/argocd-values.yaml`](../ci-cd/argocd/onprem/argocd-values.yaml) | Cài ArgoCD bản tối giản |
| [`ci-cd/argocd/onprem/applicationset.yaml`](../ci-cd/argocd/onprem/applicationset.yaml) | Sinh 7 Application, deploy lần lượt từng cái |
| [`ci-cd/argocd/onprem/cluster-in-cluster.yaml`](../ci-cd/argocd/onprem/cluster-in-cluster.yaml) | Giới hạn ArgoCD chỉ theo dõi namespace `fintech`, giảm tải cho kube-apiserver |

> **Vì sao Dockerfile có `--platform=$BUILDPLATFORM`:** Mac là ARM (arm64), còn VM là x86_64. Stage Maven chạy native ARM nên nhanh. File JAR không phụ thuộc CPU, nên stage runtime vẫn ra image `linux/amd64`. `--mount=type=cache` giữ lại thư mục `~/.m2` giữa các lần build.

### 10.2 Token GitHub và secret `ghcr` cho cluster

Cần 3 token, mỗi token chỉ có đúng quyền nó cần:

| Token | Loại | Quyền | Dùng ở đâu |
|---|---|---|---|
| A, credential `ghcr` | Classic PAT | `write:packages` | Jenkins: push image |
| B, credential `github-push` | Fine-grained PAT, chỉ cho repo này | *Contents: Read and write* | Jenkins: commit tag GitOps |
| C | Classic PAT | `read:packages` | Secret `ghcr` trong namespace `fintech`, để node pull image |

**Tạo token classic (A và C):** *GitHub → avatar → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token (classic)*. Đặt *Note* (`jenkins-ghcr-push` hoặc `k8s-lab-ghcr-pull`), *Expiration* 90 days, chỉ tick đúng scope trong bảng trên, rồi copy token ngay sau khi tạo. Fine-grained token chưa hỗ trợ đầy đủ GHCR, nên A và C phải là token classic.

**Tạo token fine-grained (B):** *Developer settings → Personal access tokens → Fine-grained tokens → Generate new token*. *Resource owner*: tài khoản của bạn. *Repository access*: **Only select repositories** rồi chọn repo này. *Repository permissions*: **Contents: Read and write**.

**Tạo secret `ghcr` bằng token C** (trên `k8s-cp-01`). Image trên GHCR mặc định là private, nên node cần secret này để pull:
```bash
read -rs -p "Dán token read:packages: " GHCR_PULL_TOKEN; echo     # nhập ẩn, không lưu vào history
kubectl create secret docker-registry ghcr -n fintech \
  --docker-server=ghcr.io \
  --docker-username=<github-user> \
  --docker-password="$GHCR_PULL_TOKEN" \
  --dry-run=client -o yaml | kubectl apply -f -
unset GHCR_PULL_TOKEN
kubectl get secret ghcr -n fintech
```
Khi token hết hạn, tạo token mới rồi chạy lại đúng các lệnh trên. Tên `ghcr` khớp với `imagePullSecrets` trong `values/onprem/common.yaml`.

Token A và B lưu vào trình quản lý mật khẩu, sẽ được nhập vào Jenkins ở mục 10.4.

### 10.3 Chuẩn bị Mac và GitHub

1. **Docker Desktop:** vào *Settings → Resources → Advanced*, đặt **CPU ≥ 6**, **Memory ≥ 8 GB**, Disk ≥ 64 GB, rồi bấm *Apply & restart*. Kiểm tra bằng `docker info --format '{{.NCPU}} CPU | {{.MemTotal}} bytes'`.
2. **Tắt workflow GitHub Actions `ci-cd.yml`** (bản AWS/ECR). Workflow này chạy mỗi lần push lên `main` và báo lỗi vì không có credential AWS: *GitHub → Actions → Fintech Platform CI/CD → … → Disable workflow*, hoặc `gh workflow disable "Fintech Platform CI/CD"`.
3. Cổng **8090** trên Mac phải trống (`lsof -nP -iTCP:8090 -sTCP:LISTEN` không in gì).

### 10.4 Chạy Jenkins và tạo pipeline

```bash
cd ci-cd/jenkins
docker compose up -d --build
docker compose exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

1. Mở `http://localhost:8090` và dán mật khẩu ở trên.
2. Chọn **Select plugins to install → None** (plugin cần thiết đã được cài sẵn từ `plugins.txt`), rồi tạo user admin.
3. *Manage Jenkins → Credentials → System → Global → Add Credentials*, kiểu **Username with password**:
   - ID `ghcr`: username GitHub, password là token A.
   - ID `github-push`: username GitHub, password là token B.
4. *New Item* → tên `fintech-cicd` → chọn **Pipeline**:
   - *Pipeline → Definition*: **Pipeline script from SCM**
   - *SCM*: Git, *Repository URL*: `https://github.com/Benjaminnhnn/Building-cloud-native-fintech-microservices-platform.git`
   - *Branch*: `*/main`
   - *Script Path*: `ci-cd/jenkins/Jenkinsfile`
5. Bấm **Build Now** một lần để Jenkins đọc `parameters` và `triggers` từ Jenkinsfile. Lần đầu tiên tự build cả 7 service (khoảng 20–40 phút, các lần sau nhanh hơn nhờ cache Maven). Từ lần sau có thể dùng **Build with Parameters → BUILD_ALL**.

Kết quả:
- Image nằm trong *GitHub profile → Packages*, mỗi service có tag `<commit-sha>` và `latest`. **Giữ package ở chế độ private.**
- Trên `main` có commit `chore(gitops): deploy <sha> (...) [skip ci]` sửa các file `values/onprem/images/*.yaml`.

**Pipeline tự chọn service cần build** theo các file thay đổi kể từ lần build thành công trước:
- Sửa `services/user-service/...` thì chỉ build `user-service`.
- Sửa `pom.xml` gốc, `services/common-lib`, `services/proto-contracts`, `proto/` thì build cả 7.
- Commit GitOps của Jenkins không khớp service nào nên không bị lặp build.

### 10.5 (Dự phòng) Build tay trên Mac

Dùng khi Jenkins tạm thời không chạy được mà cần đẩy gấp một image:
```bash
echo <token_A> | docker login ghcr.io -u <github-user> --password-stdin
docker buildx build --platform linux/amd64 -f services/user-service/Dockerfile \
  -t ghcr.io/<github-user-viet-thuong>/user-service:<tag> --push .
```
Sau đó sửa `tag:` trong `infrastructure/helm/values/onprem/images/user-service.yaml` rồi push lên `main` để ArgoCD deploy.

---

## 11. CD: deploy 7 microservice bằng ArgoCD

Chạy trên `k8s-cp-01`. Phải làm xong mục 9 (tầng dữ liệu) và có secret `ghcr` (mục 10.2). Mục 10.4 cũng phải build xong ít nhất một lần, để GHCR đã có image.

```bash
git clone https://github.com/<github-user>/<repo>.git ~/fintech    # lần sau chỉ cần: cd ~/fintech && git pull
cd ~/fintech
```

### 11.1 Values on-prem

Các file values đã có sẵn trong repo. ArgoCD ghép chúng theo thứ tự, **file sau ghi đè file trước**:

| Thứ tự | File | Nội dung |
|---|---|---|
| 1 | `values/<svc>.yaml` | Values gốc (AWS): port, env riêng từng service |
| 2 | [`values/onprem/common.yaml`](../infrastructure/helm/values/onprem/common.yaml) | Ghi đè `REDIS_HOST: redis-master`, `kafka:9092`, resources, probes, 1 replica, tắt HPA và PDB, `imagePullSecrets: ghcr` |
| 3 | [`values/onprem/<svc>.yaml`](../infrastructure/helm/values/onprem/api-gateway.yaml) | Tinh chỉnh riêng (hiện chỉ có `api-gateway`: Ingress Traefik, host `api.fintech.lab`) |
| 4 | `values/onprem/images/<svc>.yaml` | Image và tag trên GHCR, do Jenkins cập nhật |

Nội dung chính của `common.yaml`:

```yaml
imagePullSecrets:
  - name: ghcr
replicaCount: 1
autoscaling:
  enabled: false
podDisruptionBudget:
  enabled: false
resources:
  requests: { cpu: 50m, memory: 320Mi }
  limits:   { cpu: 1000m, memory: 640Mi }
probes:
  path: /actuator/health
  initialDelaySeconds: 120
  periodSeconds: 15
env:
  # SerialGC tiết kiệm khoảng 50-100 MB mỗi JVM so với G1 trong container nhỏ
  JAVA_TOOL_OPTIONS: "-XX:+UseSerialGC -Xss512k -XX:ReservedCodeCacheSize=64m"
  DB_HOST: pg-rw.fintech-data.svc.cluster.local
  REDIS_HOST: redis.fintech-data.svc.cluster.local
  KAFKA_BOOTSTRAP_SERVERS: kafka.fintech-data.svc.cluster.local:9092
  MANAGEMENT_TRACING_SAMPLING_PROBABILITY: "0.0"     # chưa có Jaeger
```

Muốn đổi cấu hình on-prem thì sửa các file này, commit lên `main`. ArgoCD sẽ tự áp dụng.

### 11.2 Cài ArgoCD

```bash
helm repo add argo https://argoproj.github.io/argo-helm
helm install argocd argo/argo-cd -n argocd --create-namespace \
  -f ci-cd/argocd/onprem/argocd-values.yaml --wait --timeout 10m

# Chỉ cho ArgoCD theo dõi namespace "fintech" (namespaced mode).
# Bỏ bước này thì ArgoCD watch MỌI resource của cluster, kube-apiserver phình ~1 GB và làm control-plane quá tải.
kubectl apply -f ci-cd/argocd/onprem/cluster-in-cluster.yaml
kubectl -n argocd rollout restart statefulset argocd-application-controller

kubectl get pods -n argocd            # 5 pod Running (không có dex, notifications)
kubectl top pods -n argocd            # tổng khoảng 300–600 Mi
kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath='{.data.password}' | base64 -d; echo
```

Thêm `argocd.fintech.lab` vào file hosts của Windows (cùng dòng với mục 12.1):
```
192.168.10.200  api.fintech.lab grafana.fintech.lab argocd.fintech.lab
```
Mở `http://argocd.fintech.lab` và đăng nhập bằng `admin` cùng mật khẩu ở trên. Sau khi đăng nhập, đổi mật khẩu (*User Info → Update password*) rồi xóa secret `argocd-initial-admin-secret`.

### 11.3 Tạo ApplicationSet

```bash
kubectl apply -f ci-cd/argocd/onprem/applicationset.yaml
kubectl get applications -n argocd -w
```

ArgoCD sinh 7 Application và **sync lần lượt từng cái** (`RollingSync`, `maxUpdate: 1`): service trước phải `Healthy` thì mới tới service sau. Lần đầu mất khoảng 15–20 phút vì mỗi JVM khởi động chậm. Deploy lần lượt như vậy để 7 JVM không khởi động cùng lúc, tranh nhau CPU rồi bị liveness probe kill hàng loạt, và cũng để không làm cạn RAM khi rollout.

Xem tiến độ:
```bash
kubectl get applicationset fintech-onprem -n argocd -o jsonpath='{range .status.applicationStatus[*]}{.application}{"\t"}{.status}{"\t"}{.message}{"\n"}{end}'
kubectl get pods -n fintech -w
```

### 11.4 Quy trình hằng ngày và rollback

```
git push lên main  →  (≤2 phút) Jenkins test + build + push GHCR + commit tag
                   →  (≤3 phút) ArgoCD thấy tag mới → rollout từng service
```

- Muốn ArgoCD áp dụng ngay, bấm **Refresh** trên UI, hoặc chạy `kubectl -n argocd annotate application <svc> argocd.argoproj.io/refresh=normal --overwrite`.
- **Rollback:** dùng `git revert` cho commit `chore(gitops)` tương ứng (hoặc sửa tay `tag:` trong `values/onprem/images/<svc>.yaml` về tag cũ), rồi push. ArgoCD sẽ deploy lại tag cũ. Tránh rollback trên UI của ArgoCD vì lần sync sau sẽ quay lại theo Git.
- Muốn xem đang chạy tag nào: `grep tag infrastructure/helm/values/onprem/images/*.yaml`.
- **Không dùng `helm install/upgrade` tay** cho 7 service, vì ArgoCD là nơi duy nhất quản lý chúng.

### 11.5 Xử lý sự cố CI/CD

| Triệu chứng | Nguyên nhân | Cách xử lý |
|---|---|---|
| Build báo `exec format error` | dind chưa có giả lập amd64 | `docker compose exec jenkins docker run --privileged --rm tonistiigi/binfmt --install amd64` |
| Test lỗi `Could not find a valid Docker environment` | Testcontainers không kết nối được dind | `docker compose ps` (service `docker` phải chạy), xem biến `DOCKER_HOST` trong compose |
| Push GHCR `denied` | Token A thiếu `write:packages`, hoặc sai username | Tạo lại PAT, cập nhật credential `ghcr` |
| Build treo lâu rồi fail với `lookup ghcr.io … no such host` | Mac đổi mạng hoặc ngủ giữa lúc build, DNS trong dind bị mất tạm thời | Kiểm tra `docker compose exec jenkins getent hosts ghcr.io`, rồi bấm **Build Now**. Build sau tự gom mọi thay đổi kể từ lần build thành công trước |
| Stage *Update GitOps* `403` | Token B thiếu *Contents: write*, hoặc nhánh `main` có branch protection | Sửa quyền token, hoặc cho phép bypass |
| Jenkins không tự chạy khi push | Chưa chạy lần đầu nên `pollSCM` chưa được đăng ký | Bấm *Build Now* một lần |
| Application `Unknown`, lỗi `valueFiles` | Thư mục `values/onprem/` chưa có trên `main` | Merge code lên `main` |
| Application `OutOfSync` mãi không sync | Chưa bật Progressive Syncs | `kubectl -n argocd get cm argocd-cmd-params-cm -o yaml \| grep progressive` phải là `"true"`, rồi `kubectl -n argocd rollout restart deploy argocd-applicationset-controller` |
| Pod `ImagePullBackOff` | Thiếu secret `ghcr` trong namespace `fintech`, token C hết hạn, hoặc tag chưa được push | Mục 10.2, `kubectl describe pod` |
| Pod ArgoCD `OOMKilled` | `limits` quá thấp | Tăng `limits.memory` của thành phần đó trong `argocd-values.yaml`, rồi `helm upgrade` |
| Đã có tag mới trên `main` nhưng app vẫn chạy image cũ, ApplicationSet báo app đó **Progressing** mãi | RollingSync chờ app Healthy rồi mới làm tiếp. App đang chạy image hỏng thì không bao giờ Healthy, nên hàng chờ bị kẹt | Sync tay app đó: `kubectl -n argocd patch application <svc> --type merge -p '{"operation":{"initiatedBy":{"username":"admin"},"sync":{"revision":"main"}}}'` (hoặc nút **Sync** trên UI) |
| Đang rollout mà `kubectl logs deploy/<svc>` vẫn ra log lỗi cũ | `logs deploy/…` tự chọn một Pod, có thể là Pod cũ | Xem log theo **tên Pod mới**: `kubectl get rs,pods -n fintech -l app.kubernetes.io/instance=<svc>` |

> Muốn bỏ Progressive Syncs (tính năng này của ArgoCD vẫn đang được hoàn thiện): xóa khối `strategy` trong `applicationset.yaml` và thêm `syncPolicy.automated: { prune: true, selfHeal: true }`. Khi đó, mỗi lần nên chỉ đổi tag của 1–2 service để tránh nhiều JVM rollout cùng lúc.

---

## 12. Truy cập và kiểm thử

### 12.1 Khai báo DNS trên Windows

Mở **Notepad bằng quyền Administrator**, sửa file `C:\Windows\System32\drivers\etc\hosts` và thêm dòng:

```
192.168.10.200  api.fintech.lab grafana.fintech.lab
```

### 12.2 Kiểm tra

```bash
# Từ Windows (PowerShell) hoặc từ VM
curl http://api.fintech.lab/actuator/health

# End-to-end test có sẵn trong repo: đăng ký, đăng nhập, mở tài khoản, chuyển tiền.
# Chạy trên k8s-cp-01 thì VM cần phân giải được api.fintech.lab (Traefik định tuyến theo Host):
echo "192.168.10.200  api.fintech.lab grafana.fintech.lab argocd.fintech.lab" | sudo tee -a /etc/hosts
GATEWAY_URL=http://api.fintech.lab ./scripts/e2e-test.sh; echo "exit=$?"     # E2E smoke test passed. / exit=0
```

Khi tự gọi API bằng `curl`, đặt body JSON trong **dấu nháy đơn**. Trong dấu nháy kép, bash hiểu dấu `!` (ví dụ trong mật khẩu `ChangeMe123!`) là lệnh gọi lại lịch sử, làm hỏng request:
```bash
curl -s -H 'Content-Type: application/json' \
  -d '{"email":"a@b.c","password":"ChangeMe123!","firstName":"A","lastName":"B"}' \
  http://api.fintech.lab/api/v1/auth/register
```

### 12.3 Swagger từng service (qua port-forward)

```bash
kubectl port-forward -n fintech svc/user-service 8081:8081
# mở http://localhost:8081/swagger-ui.html
```

### 12.4 Grafana

- URL: `http://grafana.fintech.lab`
- Đăng nhập: `admin` / mật khẩu đã đặt ở mục 8.5
- Import dashboard của repo: *Dashboards → New → Import*, upload file `monitoring/grafana/dashboards/fintech-overview.json` và chọn datasource **Prometheus**.
- Kiểm tra Prometheus đã scrape được app: chạy `kubectl port-forward -n monitoring svc/monitoring-kube-prometheus-prometheus 9090`, mở `http://localhost:9090/targets`, phải thấy 7 target trong namespace `fintech`.

### 12.5 (Tùy chọn) Cho máy khác trong LAN truy cập

1. Trong VMware: *Virtual Network Editor → VMnet8 → NAT Settings → Add*, đặt *Host port* `80` trỏ tới `192.168.10.200:80` (TCP).
2. Trên Windows, mở PowerShell (Admin):
   ```powershell
   New-NetFirewallRule -DisplayName "Fintech Lab HTTP" -Direction Inbound -Protocol TCP -LocalPort 80 -Action Allow
   ```
3. Trên các máy trong LAN, trỏ `api.fintech.lab` về **IP LAN của laptop** trong file hosts.

---

## 13. Vận hành hằng ngày

### 13.1 Tắt và bật lab

etcd và PostgreSQL rất dễ hỏng dữ liệu nếu bị **ngắt điện đột ngột**.

**Cách nhanh và an toàn:** trong VMware, chọn *VM → Power → Suspend* cho cả 2 VM. Khi bật lại, chọn *Resume*.

**Cách tắt hẳn:**
```bash
# trên k8s-cp-01
kubectl drain k8s-worker-01 --ignore-daemonsets --delete-emptydir-data
ssh devops@192.168.10.11 'sudo shutdown -h now'
sudo shutdown -h now
```

Khi bật lại: khởi động `k8s-cp-01` trước, đợi khoảng 1 phút rồi mới bật `k8s-worker-01`. Sau đó chạy:
```bash
kubectl uncordon k8s-worker-01
```

### 13.2 Cập nhật phiên bản app

Push code lên `main` là đủ. Jenkins build và commit tag mới, sau đó ArgoCD tự deploy (mục 11.4).

```bash
# Theo dõi
kubectl get applications -n argocd
kubectl get pods -n fintech -w

# Rollback một service: revert commit GitOps tương ứng rồi push
git log --oneline -- infrastructure/helm/values/onprem/images/transaction-service.yaml
git revert <commit-gitops> && git push
```

### 13.3 Lệnh hay dùng

```bash
kubectl get pods -A                                   # tổng quan
kubectl top pods -n fintech --sort-by=memory          # ai ăn RAM
kubectl logs -n fintech deploy/transaction-service -f # log realtime
kubectl get events -n fintech --sort-by=.lastTimestamp | tail -20
helm list -n fintech
```

### 13.4 Backup tối thiểu

```bash
# Dump toàn bộ database ra file trên cp-01
for db in user account transaction payment notification ledger; do
  kubectl exec -n fintech-data pg-1 -c postgres -- pg_dump -U postgres -Fc fintech_$db > backup_${db}_$(date +%F).dump
done
```

Ngoài ra, nên chụp snapshot VMware định kỳ, khi các VM đang **tắt** hoặc **suspend**.

---

## 14. Xử lý sự cố

| Triệu chứng | Nguyên nhân thường gặp | Cách kiểm tra và xử lý |
|---|---|---|
| Node `NotReady` | Calico chưa chạy, hoặc swap còn bật | `kubectl get pods -n calico-system`, `free -h`, `journalctl -u kubelet -f` |
| Pod `ImagePullBackOff` | Thiếu secret `ghcr`, PAT sai, tên owner viết hoa | `kubectl describe pod <pod> -n fintech`, rồi xem phần Events |
| Pod `CrashLoopBackOff` | DB, Kafka hoặc Redis chưa sẵn sàng, sai password | `kubectl logs <pod> -n fintech --previous` |
| Pod bị restart liên tục dù log không lỗi | Liveness probe kill vì JVM khởi động chậm | Tăng `probes.initialDelaySeconds`, deploy tuần tự |
| `OOMKilled` | Limit 640Mi không đủ cho service đó | Tăng `resources.limits.memory` cho riêng service đó trong `values/onprem/<svc>.yaml` |
| Pod `Pending` | Hết RAM trên node, hoặc PVC chưa bind | `kubectl describe pod`, `kubectl get pvc -A`, `kubectl top nodes` |
| Lỗi Flyway `database does not exist` | CNPG chưa chạy `postInitSQL` | Kiểm tra như mục 9.3. Nếu thiếu DB, tạo tay bằng `psql` |
| Lỗi `NOAUTH Authentication required` | Thiếu `SPRING_DATA_REDIS_PASSWORD` | Kiểm tra secret `fintech-platform-secrets` |
| Kafka không khởi động, log nhắc `port` | Quên `enableServiceLinks: false` | Sửa manifest Kafka |
| Ingress trả 404 | Sai host header hoặc Ingress chưa được tạo | `kubectl get ingress -n fintech`, dùng `curl -H 'Host: api.fintech.lab' http://192.168.10.200/actuator/health` |
| Không có EXTERNAL-IP (`<pending>`) | Chưa áp dụng IPAddressPool của MetalLB | `kubectl get ipaddresspool -n metallb-system` |
| `ServiceMonitor` lỗi khi `helm install` | Chưa cài kube-prometheus-stack | Làm lại mục 8.5 trước |
| Cluster chập chờn, etcd timeout | Windows đang swap RAM của VM | Bật "Fit all VM memory into reserved host RAM", đóng bớt ứng dụng trên Windows |
| `kubectl` báo `TLS handshake timeout`, `kube-controller-manager`/`kube-scheduler` CrashLoopBackOff | Control-plane thiếu RAM: `uptime` load rất cao, `vmstat` cột `bi` đọc đĩa liên tục (page-cache thrashing, không có swap), `kube-apiserver` RSS gần 1 GB | Tăng cp lên **4 GB** (mục 5.1), dành RAM cho hệ thống (mục 7.7), cài ArgoCD ở namespaced mode (mục 11.2), tắt FRR của MetalLB (mục 8.3). Kiểm tra bằng `free -h`, `uptime`, `vmstat 2 5`, `ps -eo rss,comm --sort=-rss \| head` |
| VMware báo *Not enough physical memory … decrease to N MB* | Tổng RAM của các VM vượt phần dành sẵn cho VM (mục 4.2) | Đặt đúng 4096 MB + 8192 MB, đóng bớt ứng dụng trên Windows |
| Sau khi resume VM, pod lỗi kết nối | Giờ hệ thống bị lệch | `timedatectl`, `sudo systemctl restart systemd-timesyncd` |

Sự cố về truy cập từ xa (tunnel, WARP) xem [remote-access-cloudflare.md, mục 8](remote-access-cloudflare.md#8-xử-lý-sự-cố).

**Reset cluster để làm lại từ đầu:** rollback về snapshot `node-prepared` (mục 6.4). Hoặc chạy trên cả 2 node:

```bash
sudo kubeadm reset -f
sudo rm -rf /etc/cni/net.d $HOME/.kube /opt/local-path-provisioner
```

---

## 15. Lộ trình nâng cấp lên production

Các bước dưới đây được sắp xếp theo mức độ ưu tiên. Một số bước đòi hỏi phần cứng mạnh hơn laptop 16 GB.

| # | Hạng mục | Giải pháp đề xuất |
|---|---|---|
| 1 | **GitOps nhiều môi trường** | Đã có ArgoCD cho lab (mục 11). Bước tiếp theo: thêm staging/production và promote tag giữa các môi trường |
| 2 | **Quản lý secret** | Sealed Secrets, hoặc External Secrets kết hợp HashiCorp Vault. Chart đã có sẵn template `externalsecret.yaml` |
| 3 | **TLS** | cert-manager với CA nội bộ, bật `ingress.tls` |
| 4 | **Probe đúng chuẩn** | Tách `/actuator/health/liveness` và `/actuator/health/readiness`, để Redis hoặc Kafka down không làm restart pod |
| 5 | **Tracing và logging** | Jaeger hoặc Tempo, Loki + Promtail (nhẹ hơn ELK) |
| 6 | **Alerting** | Bật Alertmanager, nạp rule trong `monitoring/prometheus/alerts.yml` dưới dạng `PrometheusRule` |
| 7 | **HA control-plane** | 3 control-plane, dùng kube-vip làm VIP cho API server |
| 8 | **HA dữ liệu** | CNPG 3 instance, Kafka 3 broker, Redis Sentinel |
| 9 | **Storage phân tán** | Longhorn hoặc Rook-Ceph thay local-path, để pod di chuyển giữa node mà không mất dữ liệu |
| 10 | **Backup và DR** | Velero cho tài nguyên K8s, CNPG backup ra MinIO/S3 kèm WAL archiving (PITR) |
| 11 | **Bảo mật** | Pod Security Admission (`restricted`), NetworkPolicy deny-by-default, Kyverno, quét image bằng Trivy trong CI |
| 12 | **Bảo vệ node** | Lab đã dành RAM cho hệ thống (mục 7.7). Production thêm: control-plane có taint, không chạy app; tăng `evictionHard` và `kubeReserved` theo kích thước node; cảnh báo khi RAM node vượt khoảng 85% |

**Về swap trên production:** tắt swap đổi lại việc node bị OOM hoặc thrashing khi thiếu RAM, thay vì chậm dần. Bật swap **không** phải cách chữa: etcd và kube-apiserver mà bị đẩy ra swap thì vẫn timeout. Cách phòng đúng là control-plane riêng và đủ RAM, `requests` sát thực tế, dành RAM cho hệ thống (hàng 12), và cảnh báo khi RAM node vượt khoảng 85%. Tính năng *NodeSwap* (`LimitedSwap`) chỉ nên cân nhắc cho **worker**, không dùng cho node chạy control-plane hoặc etcd.

Với 7 microservice và đầy đủ HA, cần khoảng **64 GB RAM** (3 control-plane + 3 worker).

---

## Phụ lục: Checklist triển khai

- [ ] Windows: nguồn điện, sleep, tắt Hyper-V/VBS, VMware memory setting
- [ ] VMnet8: `192.168.10.0/24`, gateway `.2`, tắt DHCP
- [ ] 2 VM Ubuntu 24.04, IP tĩnh, SSH được từ Windows
- [ ] Chuẩn bị node (swap, kernel, containerd, kubeadm), chụp snapshot `node-prepared`
- [ ] `kubeadm init`, `join`, Calico; cả 2 node `Ready`
- [ ] Kubelet reserved và eviction (mục 7.7): Allocatable nhỏ hơn Capacity khoảng 1000Mi trên cả 2 node
- [ ] local-path, metrics-server, MetalLB, Traefik có IP `192.168.10.200`
- [ ] kube-prometheus-stack, CNPG operator
- [ ] Tầng dữ liệu: 6 database, Kafka, Redis trả `PONG`
- [ ] Secret `fintech-platform-secrets` và `ghcr`
- [ ] Workflow `ci-cd.yml` (AWS) đã tắt; Docker Desktop ≥ 6 CPU, 8 GB
- [ ] Jenkins trên Mac: credential `ghcr`, `github-push`; job `fintech-cicd` build xanh, 7 image có trong Packages
- [ ] ArgoCD cài xong, ApplicationSet `fintech-onprem` sync hết, 7 pod `Running`
- [ ] File hosts trên Windows, `/actuator/health` trả `UP`
- [ ] `scripts/e2e-test.sh` pass
- [ ] Grafana thấy metrics của 7 service
