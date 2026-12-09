# Họa Men — Ghi chú kỹ thuật chế độ Liên Minh (Archive / Backend)

> **Cập nhật 10/12/2026:** Chế độ **Liên Minh 2v2** đã được ẩn khỏi Menu chính của **Họa Men 2.0** theo định hướng tập trung vào trải nghiệm 1v1 tinh gọn (Đấu AI, 2 Người Một Máy, Sảnh Trực Tuyến 1v1). Tài liệu bên dưới lưu trữ các quyết định kỹ thuật & migration PostgreSQL vẫn được bảo toàn ở tầng backend/protocol để tương thích dữ liệu cũ.

## Quyết định hiện tại ngày 03/12/2026

- Người dùng yêu cầu gỡ Replay, tạo/chơi thử thách và Best-of-3.
- Liên minh 2v2 là chế độ online đủ bốn người. Nút Liên minh ở menu mở sảnh tạo hoặc tham gia phòng 2v2. Luồng chơi chung máy và bài demo Tiếp sức cục bộ đã được gỡ.
- Luật `alliance_v0`, version 1 phục vụ máy chủ online. Cân bằng và trải nghiệm phối hợp cần được playtest với bốn người thật.
- Checkout nền là `dev` tại `11b2254`, gồm bản redesign Chu Đậu của người dùng. Các thay đổi hiện được kiểm tra trong workspace.

## Luật và luồng online

- `AllianceEngine` nhận một `AllianceTurn` gồm góp bài tùy chọn và nước chính. Reducer chấp nhận cả lượt hoặc trả mã lỗi. Các test kiểm tra bảo toàn bài, trả Tiếp sức, rút bù, lặp thế, timeout và kết quả.
- Phòng có bốn ghế xen kẽ hai đội. Máy chủ yêu cầu đủ bốn người kết nối và sẵn sàng trước khi bắt đầu.
- Client chuẩn bị nước đi trên tay bài của mình. Máy chủ xác nhận match ID, state version và command ID. Gửi lại thao tác dùng cùng biên nhận.
- Mỗi người chỉ nhận tay bài của mình. Presence và đồng hồ được đồng bộ theo máy chủ. Reconnect giữ danh tính, ghế và trạng thái đã xác nhận.
- Kết thúc ván có kết quả theo đội và tái đấu khi cả bốn người xác nhận. Ván mới dùng match ID và bộ bài mới, luân phiên người đi đầu.

## Giao diện M3

- Menu và sảnh Liên minh dẫn vào phòng online bốn người. Chế độ khán giả dùng mã phòng hoặc link xem, hỗ trợ vào muộn và đồng bộ lại.
- Link được hỗ trợ là `?room=CODE` và `?watch=CODE`. Web tạo QR bằng thư viện đóng gói cục bộ. Native có đường dẫn `fivelinks://open`.
- Link Replay/thử thách cũ được bỏ qua khi đọc điều hướng. Các nút, màn nội dung, tùy chọn đấu loạt và bảng tỷ số loạt đã được gỡ.
- Các thành phần dùng design Chu Đậu và font Thư Pháp Giao Long từ bản redesign. Tùy chọn giảm chuyển động áp dụng cho bàn và hiệu ứng.
- iOS có implementation audio/haptics và job CI macOS build simulator. Cần chạy job và kiểm tra trên iPhone để nghiệm thu nền tảng này.

## Danh tính, PostgreSQL và vận hành

- Public ID tách khỏi credential. Credential được băm trước khi lưu. Kết quả online được máy chủ ghi một lần theo match ID.
- `DATABASE_URL` hoặc `NEON_DATABASE_URL` dùng chung cho leaderboard và journal. Journal tự dùng endpoint Direct tương ứng với hostname Neon pooler để giữ khóa writer theo phiên.
- Máy chủ áp migration V001–V007. Migration và dữ liệu legacy được bảo toàn để mở database từ các bản trước.
- Ledger ghi checkpoint, sự kiện, biên nhận và kết quả theo transaction. Khi restart, ván đang chạy được chốt `ABORTED_SERVER`, ngoài thống kê thắng/thua/hòa.
- API còn hoạt động gồm thống kê `/api/alliance/stats/{playerId}` và telemetry `/api/alliance/events`. API Replay/thử thách trả `404`. Yêu cầu `bestOfThree=true` từ client cũ bị từ chối.
- Job retention mặc định 90 ngày, cấu hình qua tên biến tương thích `ALLIANCE_REPLAY_RETENTION_DAYS`. Job dọn payload riêng của các trận đã kết thúc theo batch và giữ kết quả/thống kê.
- Telemetry có build, ruleset/version, nguồn và ngữ cảnh `LIVE` hoặc `TUTORIAL`. Sự kiện gameplay ghi cùng transaction journal. Sự kiện client có allowlist, giới hạn dung lượng/tần suất và chống trùng event ID.
- Preferences cũ được round-trip khi lưu, gồm các trường legacy. Desktop ghi preferences vào tệp theo cách atomic để hỗ trợ dữ liệu vượt giới hạn Java Preferences.
- Chi tiết cấu hình và rollback nằm trong [SERVER_OPERATIONS.md](SERVER_OPERATIONS.md).

## Kịch bản nghiệm thu

1. Mở Liên minh 2v2 ở menu, kết nối và tạo phòng. Mời thêm ba người bằng mã hoặc QR.
2. Bốn người sẵn sàng, chủ phòng bắt đầu. Kiểm tra lượt, tay bài và một pha Tiếp sức.
3. Mở khán giả khi chủ phòng đã bật quyền xem. Ngắt rồi nối lại một client và đối chiếu trạng thái.
4. Kết thúc ván, đối chiếu thống kê và cho cả bốn người tái đấu. Kiểm tra match ID mới và người đi đầu.

## Kiểm chứng

- PASSED cho 196 test JVM trong core, shared và server, không bỏ qua test. Có PostgreSQL cục bộ, kiểm tra API đã gỡ, từ chối Best-of-3 cũ và link điều hướng.
- PASSED cho ca Netty/PostgreSQL qua mạng loopback với bốn client và một spectator. Ca kiểm tra đi hết 63 lượt, reconnect, retry, ghi kết quả và tái đấu. P95 nhận đủ cập nhật khoảng 37,6 ms trên Windows, Intel i5-1135G7 và RAM 7,7 GiB.
- PASSED cho build Android QA, Desktop JAR, server distribution và biên dịch Web JS/Wasm. Log `.gradle/alliance-online-only-check.log`.
- PASSED trên Galaxy A24 qua USB với bản QA riêng. Menu mở sảnh Liên minh online, tạo phòng có ba ghế trống và trạng thái ghế hiển thị đúng. Điện thoại cùng ba client QA kết nối, sẵn sàng và bắt đầu cùng match ID; bàn 100 ô đã hiển thị. Ảnh nằm trong `.gradle/alliance-phone-qa/online-only-*.png`.
- PASSED cho đóng gói Web JS/Wasm production, build lại Android QA, Desktop JAR và shared JVM tests sau sửa bố cục ghế. Log `.gradle/alliance-online-only-artifacts.log`.
- PASSED cho smoke test Chrome của cả JS và Wasm ở kích thước 1280×860 và 390×844. Menu, font và hình đã được đối chiếu sau khi tải tài nguyên. Link Replay/thử thách cũ không gọi API đã gỡ và không có lỗi JavaScript. Log `.gradle/online-only-browser-js-settled.log` và `.gradle/online-only-browser-wasm.log`.
- BLOCKED cho thao tác Desktop bằng công cụ điều khiển Windows, native pipe chưa kết nối được.
- NOT_RUN cho build/runtime image Docker trong lượt QA cuối. Lần kiểm tra Docker API cục bộ không kết nối được engine pipe; workflow CI có job `build-docker` để kiểm tra image.
- NOT_RUN cho build/runtime iOS trong môi trường Windows. Job CI macOS đã được chuẩn bị.
- NOT_RUN cho deploy production và nghiệm thu trên Neon/Render thật.
- PENDING_HUMAN_VALIDATION cho trải nghiệm phối hợp và cân bằng với bốn người thật.
