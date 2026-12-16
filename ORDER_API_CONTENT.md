# Order API: Content API (Theme, Icon, Wallpaper, Widget) do server cung cấp và lọc

*Theo mẫu "Quy trình Order API: PO → Dev App → Backend → QA → PO".*
*Dev App điền phần Order (mục 1) và JSON docs (mục 2) để gửi Backend.*

- **Ngày tạo:** 16/12/2026
- **Người tạo:** Dev App
- **Trạng thái:** Chờ Backend review

---

## 1. Order API (PO điền, Dev App bổ sung JSON)

**Project**: SP198 (Themepack) `[Cần xác nhận mã project]`

**Mô tả yêu cầu**:

Ứng dụng Themepack có 4 tab nội dung: **Theme**, **Icon**, **Widget**, **Wallpaper**. Hiện app gọi thẳng API của bên thứ 3 (Kika) rồi tự lọc và tự dựng dữ liệu ở client. Cần đưa API lên server của mình để **server là nơi lấy, lọc và chuẩn hóa dữ liệu**, client chỉ gọi và hiển thị.

Luồng mỗi tab giống nhau (nên chỉ cần một bộ API dùng chung, tham số `type`):

1. Mở tab: lấy danh sách nhóm (danh mục) kèm các mục để vẽ lưới xem trước.
2. Mở một nhóm: xem toàn bộ mục trong nhóm.
3. Chọn một mục: xem chi tiết và áp dụng (đặt hình nền, ghim icon, ghim widget, hoặc áp cả theme).

Hành vi theo từng loại:

| Loại | Người dùng làm gì | Server cần trả |
| --- | --- | --- |
| Theme | Duyệt bộ sưu tập theme, xem và áp dụng cả theme (hình nền + icon + widget). | Danh sách theme; chi tiết gồm hình nền sạch, bộ icon, các mẫu widget. |
| Icon | Duyệt bộ icon, chọn icon và gán cho app trên máy. | Danh sách bộ icon kèm vài icon xem trước; chi tiết gồm từng icon và mã gói app đích. |
| Wallpaper | Duyệt hình nền theo lưới, xem và đặt làm hình nền. | Danh sách ảnh nền tĩnh sạch; chi tiết gồm ảnh để đặt. |
| Widget | Duyệt mẫu widget (Đồng hồ kim, Giờ số, Lịch, Ảnh/Daily Quote), chọn cỡ và ghim. | Danh sách mẫu kèm ảnh nền theo cỡ; chi tiết gồm cấu hình mẫu. |

Quy tắc server phải tự lọc (client sẽ không lọc nữa):

- **Widget:** chỉ trả loại Đồng hồ kim, Giờ số, Lịch, Ảnh/Daily Quote và có ít nhất một ảnh nền. Thời tiết, Pin, bảng điều khiển, GIF... không trả ở **bất kỳ** API nào (kể cả widget nằm trong chi tiết Theme).
- **Theme:** chỉ trả theme có ít nhất một thứ áp dụng được (hình nền, icon hoặc widget hợp lệ). Theme chỉ có widget bị ẩn thì không trả.
- **Icon:** chỉ trả icon có ảnh và mã gói app đích (`target`).
- **Wallpaper:** chỉ trả ảnh tĩnh (không GIF, không ảnh đã ghép icon/widget).
- **Nhóm rỗng** sau khi lọc: không trả nhóm đó.
- **Mục bị ẩn mà client gọi trực tiếp theo key:** trả lỗi không tìm thấy.
- **Mất mạng hoặc server lỗi:** client hiện trạng thái lỗi và cho thử lại (Dev App xử lý).

Ngoài phạm vi lần này: loại `sticker` (app chưa có màn hình và chưa áp dụng được), Thời tiết và Pin (Phiên bản 1.0 chưa làm), Tự thiết kế icon/widget (dữ liệu nằm trong app, không qua API).

**API bên thứ 3**: Kika (`https://backend-wallpaper.kika-backend.com`), hiện app gọi trực tiếp.
`[Cần xác nhận]` Backend lấy dữ liệu từ nguồn nào (proxy lại Kika hay dùng dữ liệu riêng) và nguồn đó đã được cấp quyền sử dụng chưa. Lưu ý: app đang nhúng sẵn khóa và chữ ký của Kika (`KikaConfig.kt`: app key, sign, duid, obid, user-agent). Theo quy tắc chung, các thông tin này phải nằm ở backend, app không giữ.

**File đính kèm (Nếu có)**:

- SDD: `sp198-themepack-sdd-v5.md`, mục API.
- Mô hình dữ liệu phía app: `themeapp/.../data/model/ContentModels.kt` (`ContentGroup`, `ContentItem`, `WidgetSpec`, `IconSpec`, `ResourceDetail`).
- Hợp đồng hiện tại của client: `themeapp/.../data/remote/ContentDataSource.kt`.

**Dev App:** Bổ sung file JSON mô tả yêu cầu API, xem mục 2.

---

## 2. JSON docs (Dev App gửi Backend)

Thông tin nào không có thì bỏ đi. Mọi response dùng chung khung `{ "code": 0, "msg": "ok", "data": ... }`. `code` khác 0 là lỗi (client đọc `msg` để hiển thị).

```json
{
  "project": "SP198",
  "feature": "Content API cho Theme, Icon, Wallpaper, Widget: server lọc, client chỉ gọi",
  "common": {
    "path_param_type": "enum: theme | icon | wallpaper | widget",
    "query": {
      "lang": "string, bắt buộc, ví dụ vi, en",
      "nation": "string, bắt buộc, ví dụ VN, US"
    },
    "supported_widget_type": {
      "1": "Đồng hồ kim",
      "3": "Giờ số",
      "4": "Lịch",
      "5": "Ảnh / Daily Quote"
    },
    "filter_rule": {
      "widget": "widget.type thuộc {1,3,4,5} VÀ có ít nhất một ảnh nền (backgroundSmall, backgroundMedium hoặc backgroundLarge). Áp dụng cả cho widgets nằm trong chi tiết theme.",
      "theme": "Có ít nhất một thứ áp dụng được: hình nền, icon (có url + target) hoặc widget hợp lệ.",
      "icon": "Mỗi icon phải có url và target (mã gói app đích).",
      "wallpaper": "Ảnh tĩnh sạch (jpg/png/webp), không GIF, không ảnh ghép."
    },
    "error_codes": {
      "0": "Thành công",
      "404": "Không tìm thấy hoặc mục bị ẩn",
      "500": "Lỗi server"
    }
  },
  "apis": [
    {
      "name": "list_content_page",
      "purpose": "Trang đầu của một tab: các nhóm kèm danh sách mục để vẽ lưới xem trước",
      "method": "GET",
      "endpoint_suggest": "/v1/content/{type}/page",
      "third_party": "Kika (gọi qua backend)",
      "input": {
        "type": "string, bắt buộc – theme | icon | wallpaper | widget (path)",
        "offset": "int, mặc định 0 – phân trang theo nhóm",
        "fetch_size": "int, mặc định 20 – số nhóm mỗi trang (app đang gửi 30)",
        "lang": "string, bắt buộc",
        "nation": "string, bắt buộc"
      },
      "output": {
        "groups": [
          {
            "key": "string – mã nhóm",
            "title": "string – tên nhóm theo ngôn ngữ lang",
            "items": "mảng content_item, xem định nghĩa bên dưới"
          }
        ]
      },
      "notes": "Trang trả ít hơn fetch_size nhóm nghĩa là hết dữ liệu (client dựa vào đây để dừng tải thêm). Nhóm rỗng sau khi lọc thì bỏ cả nhóm. Với type = theme, mỗi mục của page là bìa bộ sưu tập; key của bìa dùng để gọi list_content_category."
    },
    {
      "name": "list_content_category",
      "purpose": "Mở một nhóm: toàn bộ mục trong nhóm đó",
      "method": "GET",
      "endpoint_suggest": "/v1/content/{type}/category/{key}/resources",
      "input": {
        "type": "string, bắt buộc (path)",
        "key": "string, bắt buộc – mã nhóm (path)",
        "fetch_size": "int, mặc định 60 – số mục tối đa",
        "lang": "string, bắt buộc",
        "nation": "string, bắt buộc"
      },
      "output": {
        "key": "string",
        "title": "string",
        "items": "mảng content_item"
      },
      "notes": "Nhóm không tồn tại hoặc rỗng sau khi lọc: trả code 0 với items là mảng rỗng, hoặc code 404 (Backend chọn, báo lại Dev App). Hiện app đang gọi nhiều đường dẫn dự phòng cho mỗi loại vì không biết đường nào đúng; server mới chỉ cần một đường."
    },
    {
      "name": "get_content_resource",
      "purpose": "Chi tiết một mục để xem trước và áp dụng",
      "method": "GET",
      "endpoint_suggest": "/v1/content/{type}/resource/{key}",
      "input": {
        "type": "string, bắt buộc (path)",
        "key": "string, bắt buộc – mã mục (path)",
        "lang": "string, bắt buộc",
        "nation": "string, bắt buộc"
      },
      "output": "content_resource, xem định nghĩa bên dưới",
      "notes": "Mục bị ẩn hoặc không tồn tại: trả code 404."
    }
  ],
  "definitions": {
    "content_item": {
      "key": "string, bắt buộc – mã mục",
      "title": "string",
      "thumbUrl": "string – ảnh xem trước (tỉ lệ: theme/wallpaper 9:16, icon 1:1, widget 2:1)",
      "icons": "mảng string – tối đa 6 url icon đầu (mỗi app một), chỉ có khi type = icon",
      "widget": "object widget_spec, chỉ có khi type = widget (và có thể có ở theme)",
      "wallpaperUrl": "string, chỉ có khi type = wallpaper hoặc theme – ảnh nền tĩnh sạch, app dùng làm ảnh lưới thay cho thumbUrl"
    },
    "widget_spec": {
      "type": "int – 1 | 3 | 4 | 5",
      "layout": "int, có thể null – kiểu bố cục (mặt đồng hồ, kiểu ngày)",
      "font": "string, có thể null – tên font",
      "textColor": "string, có thể null – màu chữ, ví dụ #FFFFFF",
      "backgroundSmall": "string, null nếu không có – ảnh nền sạch cỡ nhỏ",
      "backgroundMedium": "string, null nếu không có – ảnh nền sạch cỡ vừa",
      "backgroundLarge": "string, null nếu không có – ảnh nền sạch cỡ lớn",
      "quote": "string, chỉ có khi type = 5 (Daily Quote)"
    },
    "icon_spec": {
      "title": "string – tên icon",
      "url": "string – ảnh icon",
      "target": "string – mã gói app đích, ví dụ com.android.chrome"
    },
    "content_resource": {
      "key": "string",
      "type": "string – theme | icon | wallpaper | widget",
      "title": "string",
      "thumbUrl": "string",
      "resourceUrl": "string – ảnh để tải khi áp dụng: với wallpaper/theme là ảnh nền tĩnh sạch 1080x2160, không phải ảnh ghép hay GIF",
      "previewUrls": ["string – danh sách ảnh xem trước"],
      "tags": ["string"],
      "sizeBytes": "long – dung lượng tài nguyên để app kiểm tra bộ nhớ trống",
      "icons": "mảng icon_spec – chỉ có khi type = icon hoặc theme",
      "widget": "object widget_spec – mẫu chính, chỉ có khi type = widget hoặc theme",
      "widgets": "mảng widget_spec – mọi mẫu của mục (một theme thường kèm 4-5 mẫu), chỉ gồm mẫu đã lọc"
    }
  }
}
```

### Trường bắt buộc theo từng loại

| Loại | `content_item` cần | `content_resource` cần |
| --- | --- | --- |
| theme | `key`, `title`, `thumbUrl`, `wallpaperUrl` | `resourceUrl` (nền sạch), `previewUrls`, `icons[]`, `widgets[]` (có thể rỗng) |
| icon | `key`, `title`, `thumbUrl`, `icons[]` (≤ 6) | `icons[]` đủ bộ (mỗi icon có `url` + `target`), `previewUrls` |
| wallpaper | `key`, `title`, `thumbUrl`, `wallpaperUrl` | `resourceUrl` (ảnh tĩnh), `previewUrls`, `sizeBytes` |
| widget | `key`, `title`, `thumbUrl`, `widget` | `widget`, `widgets[]`, `resourceUrl` (ảnh nền mặc định) |

---

## 3. Việc cần Backend làm / xác nhận

- [ ] Review JSON docs mục 2 và phản hồi trước khi code.
- [ ] Chốt nguồn dữ liệu (proxy Kika hay dữ liệu riêng) và quyền sử dụng. Nếu proxy Kika: backend giữ khóa/chữ ký, đặt rate limit, cache và theo dõi chi phí.
- [ ] Áp dụng **bộ lọc dùng chung** theo `filter_rule` ở mọi API, đặc biệt widget trong chi tiết theme.
- [ ] Cấu hình danh sách loại widget được bật (ví dụ biến môi trường `ENABLED_WIDGET_TYPES=1,3,4,5`), để bật lại Thời tiết/Pin ở bản sau mà không sửa code.
- [ ] Chuẩn hóa dữ liệu về đúng cấu trúc `content_item` / `content_resource`, để client bỏ phần đoán tên trường (hiện app thử nhiều tên như `items`, `resourceList`, `packList`, `thumbUrl`, `previewUrl`...).
- [ ] Chốt phân trang của `list_content_category` (hiện không có offset) và hành vi khi nhóm rỗng (404 hay mảng rỗng).
- [ ] Bàn giao endpoint kèm Swagger/Postman cho Dev App.

## 4. Việc Dev App làm sau khi có endpoint

- [ ] Thêm `BackendContentDataSource` (implement `ContentDataSource`), đổi bind trong `DataModule.kt`.
- [ ] Đổi base URL sang server của mình; xóa `KikaConfig` (khóa, sign, user-agent) khỏi app.
- [ ] Bỏ bộ lọc `isSupported()` ở `WidgetListViewModel.kt`, bỏ `fetchSize = 60` bù cho phần bị lọc, và bỏ lọc widget thiếu ảnh nền trong `ApplyThemeViewModel.kt`.
- [ ] Bỏ phần đoán tên trường và các đường dẫn dự phòng trong `KikaContentDataSource`.
- [ ] Xử lý trạng thái loading, lỗi và dữ liệu trống.

## 5. Phụ lục cho Backend: nguồn Kika (backend giữ, client không biết)

Áp dụng nếu chốt proxy Kika. **Toàn bộ phần này chỉ nằm ở backend.** Client chỉ gọi API ở mục 2 và không giữ link Kika, khóa hay chữ ký nào.

### 5.1. Địa chỉ gốc

`https://backend-wallpaper.kika-backend.com`

### 5.2. Ánh xạ API của ta sang Kika

| API của ta | `type` | Đường dẫn Kika (GET) |
| --- | --- | --- |
| `list_content_page` | theme | `/v1/api/pack/page/theme_new` |
| | icon | `/v1/api/icon/page/icon_new` |
| | widget | `/v1/api/widget/page/new/widget_new` |
| | wallpaper | `/v1/api/pack/page/control_center_new` |
| `list_content_category` | theme | `/v1/api/pack/category/{key}/resources` |
| | icon | thử lần lượt, lấy đường đầu tiên có mục: `/v1/api/icon/category/{key}/resources`, `/v1/api/icon/resource/{key}`, `/v1/api/pack/category/{key}/resources` |
| | widget | thử lần lượt: `/v1/api/widget/category/{key}/resources`, `/v1/api/widget/{key}/resource`, `/v1/api/pack/category/{key}/resources` |
| | wallpaper | thử lần lượt: `/v1/api/wallpaper/category/{key}/resources`, `/v1/api/pack/category/{key}/resources` |
| `get_content_resource` | icon | `/v1/api/icon/resource/{key}` |
| | widget | `/v1/api/widget/{key}/resource` |
| | theme, wallpaper | `/v1/api/pack/resource/{key}` |

Ghi chú: app hiện chưa biết chắc đường nào đúng cho `list_content_category`, nên thử nhiều đường. Backend nên thử một lần, chốt đường đúng cho từng `type` rồi dùng cố định. Khi gọi `list_content_category` với widget hoặc wallpaper, app đang xin 60 mục (loại khác 20). Với `get_content_resource`, app gọi `offset=0`, `fetch_size=20`.

### 5.3. Tham số và header gắn vào mọi request tới Kika

Query: `offset`, `fetch_size`, `sign`, `obid`, `duid`, `appKey`, `nation`, `androidVersion`, `language`, `manufacturer`, `appVersion`, `channel`, `packageName`, `isDebug=false`.
Lưu ý: Kika dùng tên `language` (không phải `lang`) và `appKey` (viết hoa chữ K).

Header: `Accept: application/json`, `User-Agent: {CHANNEL}/{APP_VERSION} ({DUID_RAW}/{APP_KEY}) Country/US Language/en System/android Version/{ANDROID_VERSION} Screen/420`.

Cách tính: `sign = MD5("app_key" + APP_KEY + "app_version" + APP_VERSION + "duid" + DUID_RAW)`, `duid = MD5(DUID_RAW)`. `sign` không đổi theo endpoint hay offset, nên tính một lần.

### 5.4. Thông tin xác thực (backend lưu thành biến môi trường)

| Biến môi trường | Ý nghĩa |
| --- | --- |
| `KIKA_BASE_URL` | Địa chỉ gốc ở 5.1 |
| `KIKA_APP_KEY` | Khóa ứng dụng |
| `KIKA_APP_VERSION` | Phiên bản app giả lập |
| `KIKA_DUID_RAW` | Mã thiết bị gốc |
| `KIKA_OBID` | Mã obid |
| `KIKA_CHANNEL` | Kênh / package name |
| `KIKA_ANDROID_VERSION`, `KIKA_MANUFACTURER` | Thông tin máy giả lập |

Giá trị hiện đang nằm trong `themeapp/src/main/java/com/example/themekit/data/remote/kika/KikaConfig.kt` (nhánh `themepack`). **Không ghi giá trị vào tài liệu hoặc repo mới.** Dev App gửi riêng cho Backend, Backend lưu trong biến môi trường hoặc secret manager. Sau khi backend chạy, Dev App xóa `KikaConfig.kt` khỏi app.

### 5.5. Cấu trúc response Kika để Backend chuẩn hóa

- **Lỗi:** `errCode` (chuỗi) + `errMessage`, hoặc `errorCode` (số, khác 0) + `errorMsg`.
- **Danh sách:** `data` là mảng nhóm, hoặc object bọc mảng nhóm/mục. Mảng mục có thể tên `items`, `resourceList`, `resources`, `list`, `contentList`, `packList`. Tên nhóm: `localeLanguageTitle` hoặc `title`; mã nhóm: `key`.
- **Mục:** `key`, `title`, ảnh xem trước lấy từ `thumbUrl`, hoặc `thumbnail`, `previewUrl`, `preview`, `imageUrl`, `coverUrl`, `iconUrl`, `url` (theo thứ tự ưu tiên).
- **Chi tiết:** dữ liệu nằm ở `data.item` (hoặc `data`).
- **Hình nền:** `wallContent.imageUrl` là ảnh nền tĩnh sạch (jpg 1080x2160), ưu tiên hơn `content.imageUrl` (có thể là GIF hoặc ảnh có họa tiết).
- **Icon:** `iconContent.iconConfigs[]` gồm `url`, `target` (mã gói app), `title`.
- **Widget:** `widgetContent.widgetConfigs[]` gồm `bgS`/`bgM`/`bgL` (ảnh nền sạch theo cỡ, đôi khi tên `bg_s`/`bg_m`/`bg_l`), `textColor`, `type` (chuỗi số), `widgetLayout` (chuỗi số), `font`, `dailyQuote`.
- **Tài nguyên tải về:** `resourceUrl`, hoặc `url`, `zipUrl`, `downloadUrl` (theo thứ tự ưu tiên).

Phần này được suy ra từ code client, chưa đối chiếu với response thật. Backend kiểm tra lại khi gọi thử.

## 6. Nhật ký thay đổi

| Ngày | Người sửa | Nội dung |
| --- | --- | --- |
| 16/12/2026 | Dev App | Tạo order lần đầu: gộp Theme, Icon, Wallpaper, Widget thành một bộ API dùng tham số `type`. |
| 16/12/2026 | Dev App | Thêm phụ lục mục 5: ánh xạ sang API Kika, tham số, cấu trúc response; backend giữ khóa, client chỉ gọi. |
