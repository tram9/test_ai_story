# ThemeKit — Theme, Widget & Icon Changer

> "ThemeKit" là tên tạm. Đổi trong `src/main/res/values/strings.xml` (`app_name`).

Module Android `:themeapp` nằm trong project Gradle này, tách hẳn khỏi module `:app`
(package `com.example.themekit`, cài song song được với app cũ).

| | |
|---|---|
| Ngôn ngữ / UI | Kotlin, Jetpack Compose (Material 3) |
| Kiến trúc | MVVM: Repository → ViewModel (StateFlow) → Compose |
| DI | Koin |
| Mạng | Ktor client (engine OkHttp) |
| Navigation | Navigation Compose, route type-safe (`@Serializable`) |
| Ảnh | Coil 3 |
| SDK | min 24, target 35, compile 37 |

## Chạy client

```bash
./gradlew :themeapp:installDebug        # cài lên máy/emulator đang kết nối
./gradlew :themeapp:testDebugUnitTest   # unit test
```

Hoặc trong Android Studio chọn run configuration **themeapp**.

Backend: chưa có (Milestone 2). Hiện app dùng `MockContentDataSource`, không cần mạng.

## Cấu trúc

```
com.example.themekit
├── ThemeKitApp.kt, MainActivity.kt
├── data
│   ├── model/ContentModels.kt          ApiResponse<T>, PageData, ContentGroup, ContentItem, ResourceDetail
│   ├── remote/ContentDataSource.kt     interface = 3 endpoint page / category / resource
│   ├── remote/mock/MockContentDataSource.kt
│   └── repository/                     ContentRepository, LocaleProvider (lang + nation)
├── di/AppModule.kt                     khai báo Koin; chọn ContentDataSource (Kika hoặc Mock)
└── ui
    ├── navigation/                     Routes.kt, ThemeKitNavHost.kt (bottom bar 4 tab)
    ├── browse/                         danh sách nhóm theo type, phân trang offset + fetch_size
    ├── category/                       lưới item của 1 nhóm ("Xem tất cả")
    ├── detail/                         gọi resource/{key} → link tải asset
    ├── common/Common.kt                ContentThumb, Loading/Error view
    └── theme/Theme.kt
```

Luồng dữ liệu đúng như API thật sẽ có: `page` → lấy `key` → `resource/{key}` → `resourceUrl`.

---

## Milestone 1 — Khung app + Navigation + danh sách Theme (mock) ✅

**File tạo mới:** toàn bộ thư mục `themeapp/`.

**File sửa ở project gốc:**
- `settings.gradle.kts` — `include(":themeapp")`
- `build.gradle.kts` — khai báo plugin serialization (`apply false`)
- `gradle/libs.versions.toml` — thêm version + library cho themeapp (chỉ thêm, không đổi dòng cũ).
  Coil ghim ở 3.4.0 vì 3.5+ kéo Kotlin stdlib 2.4/2.5, trong khi project đang dùng Kotlin 2.2.10.

**Mock backend:** 12 nhóm × 8 item cho mỗi type, tiêu đề theo `lang` (en/vi), mã lỗi
giống server (404 type/key sai, 400 tham số phân trang sai). Thumbnail là pseudo-URL
`gradient://RRGGBB/RRGGBB` vẽ tại chỗ, không dùng asset bên thứ ba. URL thật (`https://…`)
sẽ tự đi qua Coil.

**Test tự động** (`src/test`): decode envelope theo đúng contract API, mã lỗi → `ApiException`,
phân trang mock hết dữ liệu, `page → resource/{key}`, bản địa hoá, input sai.

**Test thủ công:**
1. Mở app → tab **Themes** hiện các nhóm (Trending, Aesthetic, …), mỗi nhóm cuộn ngang.
2. Cuộn xuống cuối → tự tải trang tiếp (4 nhóm/trang) → cuối cùng hiện "You've reached the end".
3. Kéo xuống ở đầu danh sách → pull-to-refresh.
4. Bấm **See all** → màn lưới của nhóm, nút back quay lại đúng vị trí cuộn.
5. Bấm 1 item → màn chi tiết (preview, dung lượng, tag, nút **Apply** báo "milestone sau").
6. Đổi tab Icons / Widgets / Wallpapers → tỉ lệ thumbnail đổi (1:1, 2:1, 9:16);
   quay lại tab Themes vẫn giữ vị trí cuộn.
7. Đổi ngôn ngữ máy sang Tiếng Việt → nhãn và tên nhóm chuyển sang tiếng Việt.

## Các milestone tiếp theo

2. Backend thật (Fastify + PostgreSQL + S3/R2 + CDN, ký HMAC, seed) — thư mục `backend/`
3. Retrofit + interceptor ký + Room cache (thay binding trong `DataModule`)
4. Đổi icon bằng shortcut + `IconLaunchActivity`
5. Widget: 8 provider + `WidgetRenderer` (render-to-bitmap) + mẫu clock/photo + pin + Room
6. Widget động (alarm/WorkManager)
7. Hình nền động + hiệu ứng sạc
8. (Tùy chọn) Control Center
