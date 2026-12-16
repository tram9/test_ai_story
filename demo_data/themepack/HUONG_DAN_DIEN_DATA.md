# Hướng dẫn cung cấp data Themepack (Theme, Icon, Wallpaper, Widget)

PO điền `TEMPLATE_themepack_content.json` (sao chép khối mẫu cho mỗi mục) và gửi kèm thư mục ảnh. Backend nhập file này vào hệ thống rồi phục vụ qua API đã mô tả trong `ORDER_API_CONTENT.md`. App không đọc file này trực tiếp.

## 1. Cấu trúc gửi

```
themepack_data/
├── content.json                     ← điền từ TEMPLATE_themepack_content.json
└── assets/
    ├── wallpapers/{id}.jpg
    ├── icon_sets/{id}/{file}.png
    ├── widgets/{id}/small.png | medium.png | large.png
    └── themes/{id}/preview.jpg
```

Tên file trong JSON phải **trùng đúng** tên file trong thư mục (phân biệt hoa/thường). JSON phải hợp lệ, mã hóa UTF-8.

## 2. Quy tắc chung (mọi loại)

| Trường | Bắt buộc | Quy tắc |
| --- | --- | --- |
| `id` | có | chữ thường, không dấu, nối bằng `-`, **duy nhất** trong cùng loại, **không đổi về sau** |
| `title.en` | có | tối đa ~40 ký tự (ô lưới bị cắt chữ dài); `title.vi` tùy chọn |
| `category` | có | `id` của một nhóm trong `categories` có đúng `type` của mục |
| `tags` | không | chữ thường, không dấu |
| `status` | có | `draft` (chưa hiện trên app) hoặc `published` |
| `license.confirmed` | có | `true` khi đã xác nhận được quyền dùng (kể cả font, ảnh). **Mục `false` không được phát hành.** |
| `license.source` / `note` | có | nguồn gốc (figma / tự thiết kế / mua / miễn phí), ghi tác giả hoặc link mua nếu có |
| `source.figma` | không | link Figma **kèm `node-id`** của đúng khung thiết kế mục đó, để dev đối chiếu |

Mỗi nhóm (`categories`) cần `id`, `type` (theme / icon / wallpaper / widget), `title.en`, `order` (số, nhỏ hiện trước). Một nhóm chỉ chứa một loại.

## 3. Wallpaper

| Trường | Bắt buộc | Quy tắc |
| --- | --- | --- |
| `file` | có | ảnh **tĩnh**, JPG/PNG/WebP, tỉ lệ dọc 9:16, khuyến nghị **1080×2160**, dưới ~1 MB. Không GIF, không ghép sẵn icon/widget/đồng hồ |

Ảnh nhỏ dùng cho lưới sẽ do backend tự tạo.

## 4. Icon set

| Trường | Bắt buộc | Quy tắc |
| --- | --- | --- |
| `icons[].title` | có | tên app, ví dụ Chrome |
| `icons[].target` | có | **mã gói** app đích trên Android, ví dụ `com.android.chrome`. Sai mã thì icon không gán được vào app |
| `icons[].file` | có | PNG nền trong suốt, vuông 1:1, khuyến nghị 512×512 `[Cần xác nhận với Dev App]` |

Mỗi app một icon. Một bộ nên có ít nhất 6 icon (app hiển thị 6 icon đầu làm ảnh xem trước).

## 5. Widget

App chỉ hỗ trợ 4 loại: Đồng hồ kim, Giờ số, Lịch, Ảnh/Daily Quote. Thời tiết, Pin và loại khác **không nhập** ở bản 1.0.

| `kind` | Ý nghĩa | `layout` hợp lệ (bỏ trống = mặc định) | Số tương ứng cho backend |
| --- | --- | --- | --- |
| `clock_analog` | Đồng hồ kim | `roman`, `dots`, `minimal`, (mặc định = vạch `ticks`) | type 1; layout 1, 2, 6, còn lại |
| `clock_digital` | Giờ số | `center` (mặc định), `side_low`, `side`, `right`, `corners`, `bottom` | type 3; layout (mặc định), 1, 4, 3, 5, 6 |
| `calendar` | Lịch | `calendar` (mặc định), `month`, `big_day` | type 4; layout (mặc định), 2, 3 |
| `photo` | Ảnh hoặc Daily Quote | có `quote` thì `center` (mặc định), `left`, `side`; không có `quote` thì bỏ trống | type 5; layout (mặc định), 1, 2 |

| Trường | Bắt buộc | Quy tắc |
| --- | --- | --- |
| `font` | không | `default`, `righteous`, `dm serif display`, `quicksand`, `bebas` (font khác app không dùng) |
| `textColor` | có | `#RRGGBB` |
| `background.small/medium/large` | ít nhất 1 | ảnh nền **sạch**: không in sẵn giờ, ngày, chữ hay khung đồng hồ (app tự vẽ lên trên). Tỉ lệ: small 1:1, medium khoảng 2.1:1, large 1:1. Khuyến nghị tối thiểu 1000 px cạnh ngắn |
| `quote` | khi là Daily Quote | câu trích, 1-2 câu |

Mẫu không có ảnh nền nào sẽ không hiển thị trên app.

## 6. Theme

Theme là bộ ghép, **tham chiếu theo `id`** tới wallpaper, icon set, widget đã khai báo ở các mảng khác, không chép lại dữ liệu.

| Trường | Bắt buộc | Quy tắc |
| --- | --- | --- |
| `preview` | có | ảnh xem trước dọc 9:16 (ảnh ghép toàn bộ theme trên màn hình điện thoại) |
| `wallpaper` | không | `id` trong `wallpapers` |
| `icon_set` | không | `id` trong `icon_sets` |
| `widgets` | không | danh sách `id` trong `widgets` (khuyến nghị 4-5 mẫu) |

Theme phải có **ít nhất một** trong ba thành phần trên, nếu không sẽ không phát hành. `id` tham chiếu phải tồn tại và mục được tham chiếu phải ở `published`.

## 7. Cách đưa data từ Figma

1. Mỗi mục là một khung (frame) riêng trong Figma; copy link khung đó (có `node-id`) vào `source.figma`.
2. Xuất ảnh đúng cỡ ở mục 3-6, tên file theo quy ước ở mục 1. Xuất lớp nền sạch riêng, **không** xuất bản ghép có chữ cho widget.
3. Ví dụ: khung `https://www.figma.com/design/h8Lhuzr8xVY5itYDjdh4Hc/SP198---Theme-Pack?node-id=47-41238` được ghi vào `source.figma` của mục tương ứng (theme, widget hoặc wallpaper tùy nội dung khung).

## 8. Backend kiểm tra khi nhập

- JSON hợp lệ; `id` duy nhất trong từng mảng; `category` tồn tại và đúng `type`.
- Mọi file được nhắc tới đều có trong `assets/`, định dạng và kích thước đúng.
- `license.confirmed = true` mới cho `published`.
- Theme tham chiếu `id` tồn tại và đã `published`.
- Widget: `kind` hợp lệ, `layout` đúng danh sách của `kind`, có ít nhất một ảnh nền, `textColor` đúng dạng.
- Icon: `target` đúng dạng mã gói (`a.b.c`), mỗi `target` một icon trong một bộ.
- Báo lỗi theo từng mục kèm `id`, không bỏ qua im lặng.

## 9. Cách backend ánh xạ ra API

`widgets[].kind` + `layout` đổi sang số `type` / `layout` như bảng mục 5; `background.*` đổi sang `backgroundSmall/Medium/Large`; mọi file được tải lên CDN và `thumbUrl`, `resourceUrl`... là URL tương ứng. Bộ lọc loại widget ở `ORDER_API_CONTENT.md` vẫn áp dụng.
