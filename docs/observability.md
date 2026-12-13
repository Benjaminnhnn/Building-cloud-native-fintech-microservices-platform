# Observability: OpenTelemetry, OpenSearch, Jaeger

Một pipeline (OpenTelemetry Collector) cho cả log lẫn trace, một kho lưu (OpenSearch) cho cả hai. Metrics vẫn đi Prometheus/Grafana như trước.

```
7 service ──OTLP/HTTP :4318 (traces)──────────────┐
stdout (JSON, có traceId) ──Docker fluentd driver──┤ :24224
                                                   ▼
                                    OpenTelemetry Collector
                              (tách JSON, gắn trace_id/span_id,
                               service.name, severity)
                                 │ traces              │ logs
                                 ▼                     ▼
                          Jaeger v2 ───────────► OpenSearch ◄──── OpenSearch Dashboards
                     (UI + query, lưu trace)   fintech-logs (data stream)    (index pattern fintech-logs*,
                                               jaeger-span-*/service-*        traceId → link sang Jaeger)
```

## Thành phần và file cấu hình

| Thành phần | Image | Cấu hình | RAM đo được (local) |
|---|---|---|---|
| OpenTelemetry Collector | `otel/opentelemetry-collector-contrib:0.167.0` | [`observability/otel-collector/config.yaml`](../observability/otel-collector/config.yaml) | ~55 MB |
| Jaeger v2 | `jaegertracing/jaeger:2.23.0` | [`observability/jaeger/config.yaml`](../observability/jaeger/config.yaml) | ~35 MB |
| OpenSearch | `opensearchproject/opensearch:2.19.7` | heap 512 MB, security tắt (chỉ local) | ~940 MB |
| OpenSearch Dashboards | `opensearchproject/opensearch-dashboards:2.19.7` | | ~275 MB |
| Khởi tạo | `curlimages/curl` (`opensearch-setup`) | [`observability/opensearch/`](../observability/opensearch/) | chạy một lần |

Tổng khoảng **1,3 GB**, thay cho ELK + Jaeger in-memory trước đây.

## Luồng dữ liệu

**Trace.** Spring Boot (Micrometer Tracing + bridge OpenTelemetry, có sẵn trong `common-lib` và `api-gateway`) xuất span qua OTLP tới `otel-collector:4318`. Context được truyền giữa service bằng header W3C `traceparent`, nên một request qua gateway tạo **một** trace chứa span của cả gateway lẫn service phía sau. Collector chuyển tiếp tới Jaeger, Jaeger ghi vào index `jaeger-span-YYYY-MM-DD`.

**Log.** Service ghi log JSON ra stdout (LogstashEncoder, có `service`, `level`, `traceId`, `spanId`). Docker `fluentd` logging driver (khai báo ở anchor `x-service-logging` trong `docker-compose.yml`) gửi từng dòng tới `localhost:24224` của collector. Processor `transform/logs`:
- parse JSON vào `attributes`, đưa `message` thành `body`;
- gán `severity_text`, `trace_id`, `span_id`, `resource.service.name`;
- xóa các trường trùng lặp;
- log không phải JSON (Kafka, Postgres…) lấy tên container làm `service.name`.

Exporter `opensearch/logs` ghi vào data stream `fintech-logs`.

`fluentd-async: "true"` giúp service vẫn khởi động khi collector chưa sẵn sàng; `docker compose logs` vẫn dùng được nhờ dual logging của Docker.

## Vòng đời dữ liệu (ISM)

| Policy | Áp vào | Quy tắc |
|---|---|---|
| `fintech-logs` ([file](../observability/opensearch/ism-policy.json)) | backing index của data stream `fintech-logs` | rollover mỗi ngày (hoặc 10 GB/shard), read-only sau 30 ngày, xóa sau 90 ngày |
| `jaeger-retention` ([file](../observability/opensearch/ism-policy-jaeger.json)) | `jaeger-span-*`, `jaeger-service-*`, `jaeger-dependencies-*` | xóa sau 7 ngày |

Index template [`index-template.json`](../observability/opensearch/index-template.json) khai báo `traceId`, `spanId`, `severity.text`, `resource.service.name` là `keyword` để lọc và gom nhóm. Template chỉ áp dụng cho backing index **mới**; sau khi sửa template, index hiện tại giữ mapping cũ cho tới lần rollover kế tiếp.

## Sử dụng

```bash
docker compose up -d --build
```

| Việc | Ở đâu |
|---|---|
| Xem log, lọc theo service/level | http://localhost:5601 → *Discover* → index pattern `fintech-logs*` |
| Từ một dòng log mở trace | Bấm giá trị `traceId` trong Discover (link sang Jaeger) |
| Xem trace, so sánh độ trễ giữa service | http://localhost:16686 |
| Kiểm tra pipeline | `curl localhost:13133` (collector health), `docker compose logs otel-collector` |

Truy vấn nhanh bằng API:
```bash
# Log theo traceId
curl -s -H 'Content-Type: application/json' localhost:9200/fintech-logs/_search \
  -d '{"query":{"term":{"traceId":"<traceId>"}}}'

# Số log theo service và level
curl -s -H 'Content-Type: application/json' 'localhost:9200/fintech-logs/_search?size=0' \
  -d '{"aggs":{"svc":{"terms":{"field":"resource.service.name"},"aggs":{"lvl":{"terms":{"field":"severity.text"}}}}}}'

# Danh sách service có trace (Jaeger v2: API v3)
curl -s localhost:16686/api/v3/services
```

## Đã kiểm chứng (local, docker-compose)

- `POST /api/v1/auth/register` qua gateway (HTTP 201) tạo một trace 11 span trải qua `api-gateway` và `user-service`.
- Log của `user-service` trong request đó có cùng `traceId` trong OpenSearch.
- ISM `fintech-logs` gắn vào `.ds-fintech-logs-000001`; `jaeger-retention` gắn vào `jaeger-span-*`.
- Index pattern `fintech-logs*` được tạo tự động, `traceId` hiển thị dạng link tới Jaeger.

## Ghi chú vận hành

- Jaeger v2 đã bỏ API cũ `/api/services`, `/api/traces?...`; dùng `/api/v3/...` khi gọi bằng script. UI không bị ảnh hưởng.
- Collector và Jaeger có `restart: unless-stopped` và chờ OpenSearch healthy: Jaeger thoát ngay nếu không kết nối được storage lúc khởi động.
- Security plugin của OpenSearch **chỉ tắt ở local**. Trên AWS dùng Amazon OpenSearch Service với fine-grained access control và xác thực SigV4/IRSA từ collector và Jaeger.
- Lab VMware (on-prem) chưa chạy stack này vì thiếu RAM (xem `deploy-onprem-vmware.md` mục 1.3); trên lab, `MANAGEMENT_TRACING_SAMPLING_PROBABILITY` đang là `0.0`.
