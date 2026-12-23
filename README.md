# Ghi chú

Ứng dụng ghi chú cho Android 8.0 trở lên, viết bằng Kotlin. Ghi chú và ảnh được lưu ngay trên máy.

- Chèn ảnh từ thư viện (nhiều ảnh một lần) hoặc chụp ảnh mới, ngay tại vị trí con trỏ.
- Tự lưu khi rời màn hình soạn thảo.
- Tìm kiếm tiếng Việt: gõ không dấu vẫn ra kết quả có dấu.
- Ghim, chia sẻ kèm ảnh, xóa. Có giao diện tối.

## Cài lên điện thoại

### Cách 1: Android Studio

1. Cài [Android Studio](https://developer.android.com/studio).
2. Giải nén, chọn **Open** rồi chọn thư mục `GhiChu`. Đợi Gradle Sync xong (lần đầu cần mạng, có thể mất vài phút).
3. Trên điện thoại: vào **Cài đặt > Giới thiệu điện thoại**, chạm 7 lần vào **Số hiệu bản tạo**, rồi bật **Gỡ lỗi USB** trong **Tùy chọn nhà phát triển**.
4. Cắm cáp USB, bấm nút **Run** (hình tam giác).

### Cách 2: GitHub tự build ra APK, không cần cài gì trên máy tính

1. Tạo một repository mới trên GitHub (để Private cũng được).
2. Tải toàn bộ nội dung **bên trong** thư mục `GhiChu` lên, gồm cả thư mục `.github`.
3. Mở thẻ **Actions**, đợi lượt chạy **Build APK** có dấu tích xanh, bấm vào đó và tải **GhiChu-apk** ở mục **Artifacts**.
4. Giải nén, chép `app-debug.apk` sang điện thoại, mở lên để cài. Android sẽ hỏi cho phép cài ứng dụng từ nguồn này.

## Lỗi hay gặp

- **Android Studio báo Gradle JDK không tương thích:** vào **Settings > Build, Execution, Deployment > Build Tools > Gradle**, đặt **Gradle JDK** là 17 hoặc 21.
- **Android Studio gợi ý nâng cấp Android Gradle Plugin:** có thể bỏ qua.

Gỡ ứng dụng sẽ xóa toàn bộ ghi chú. Khi có bản mới, hãy cài đè lên bản cũ. Khóa ký `app/debug.keystore` giúp việc cài đè hoạt động, nên đừng xóa tệp này.

## Cấu trúc mã

| Thư mục | Nội dung |
| --- | --- |
| `data/NoteContent.kt` | Quy tắc chèn, bỏ ảnh trong nội dung |
| `data/NoteStore.kt`, `data/ImageStore.kt` | Lưu ghi chú (SQLite) và tệp ảnh |
| `ui/MainActivity.kt` | Danh sách và tìm kiếm |
| `ui/EditorActivity.kt` | Màn hình soạn thảo |
| `app/src/test` | Test, chạy bằng `gradlew test` |
