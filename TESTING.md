# AOV Map Assistant — kiểm thử bản APK

## Phạm vi hiện có
- HUD nổi cung cấp thông tin chiến thuật; không tự điều khiển trận đấu.
- Bộ chọn tướng, tình huống, tuyến đường minh họa, mục tiêu và nhật ký trận.
- Ghi chú đối thủ thủ công; vị trí cũ phải được xem là dữ liệu tham khảo.
- Chụp một khung hình màn hình sau khi người dùng chủ động cấp quyền Android; ảnh được lưu tạm trong cache ứng dụng và chỉ được chia sẻ khi người dùng chọn ứng dụng nhận.

## Checklist kiểm thử trên thiết bị
1. Cài APK và mở ứng dụng; kiểm tra màn hình chính không bị văng.
2. Mở quyền hiển thị trên ứng dụng khác, bật HUD nổi, kéo biểu tượng và mở/đóng menu.
3. Mở các mục Bản đồ, Mục tiêu, Giao tranh, Tướng, Trang bị, Đối thủ; thử các nút và hộp thoại.
4. Lưu ghi chú đối thủ, thoát/mở lại ứng dụng và kiểm tra lịch sử còn tồn tại.
5. Chọn ảnh trận đấu từ thư viện; thử cắt từng góc và gửi toàn ảnh; kiểm tra ứng dụng chia sẻ nhận được ảnh.
6. Thử chụp màn hình bằng MediaProjection: cấp quyền, chuyển sang trận thử hoặc màn hình không nhạy cảm, chờ thông báo hoàn tất, chạm thông báo và xác nhận hộp thoại chia sẻ có ảnh.
7. Thu hồi quyền chụp/overlay rồi thử lại; ứng dụng cần báo lỗi hoặc dừng tính năng thay vì treo.
8. Kiểm tra xoay màn hình, chuyển app, quay lại app, và đóng ứng dụng.

## Giới hạn cần biết
- Chưa có nhận diện minimap tự động đáng tin cậy, theo dõi liên tục hoặc định vị tọa độ tướng trong trận.
- Phần cắt góc ảnh chỉ là bước chuẩn bị ảnh; người dùng cần xác nhận vùng minimap phù hợp.
- Tuyến đường trên sơ đồ là minh họa, không phải tọa độ minimap game.
- MediaProjection phụ thuộc phiên bản Android và hành vi của thiết bị; cần kiểm thử thực tế trước khi coi là ổn định.
- Không dùng ảnh chụp màn hình chứa thông tin riêng tư khi chia sẻ sang ứng dụng khác.
