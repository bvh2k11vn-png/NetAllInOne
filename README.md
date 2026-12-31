# NetAllInOne (Android Kotlin - Ready for GitHub Actions)

Bộ mã nguồn ứng dụng Android kết hợp **VPN Tunnel (`VpnService`)**, **Proxy Config + Quét cổng nhanh**, **APN Copy & Mở cài đặt hệ thống**, **Game-Only routing**, và **lưu thông tin đăng nhập mã hóa**.

## Cách build file APK trực tiếp bằng điện thoại (qua GitHub Actions)
1. Giải nén file zip này trên điện thoại và tải toàn bộ các file/thư mục bên trong (bao gồm thư mục ẩn `.github/workflows/build-apk.yml`) lên repo `NetAllInOne` trên GitHub.
2. Vào tab **Actions** trên GitHub -> chọn workflow **Build Android APK** -> bấm **Run workflow**.
3. Chờ khoảng 2–3 phút để GitHub tự biên dịch xong, bấm vào lượt chạy vừa hoàn tất -> tải file **`NetAllInOne-debug-apk`** về máy, giải nén ra file **`app-debug.apk`** và cài đặt lên Android.
