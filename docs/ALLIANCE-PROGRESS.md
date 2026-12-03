# Alliance: quyết định và tiến độ

## Baseline

- Checkout `dev` tại `77c885ff0d4108cef327f40c408d6cdc39c464ba`, trùng commit bàn giao và SHA remote trả về qua `git ls-remote origin refs/heads/dev` ngày 02/12/2026. Worktree sạch trước khi bắt đầu M1.
- Giữ Classic/Tactical và stack KMP/Compose/Ktor. Alliance `alliance_v0`, version 1 là luật thử nghiệm, chưa được playtest hay công bố là cân bằng.
- Luồng 2v2 cục bộ, online, xem trận, replay, thử thách và đấu loạt đã có trong mã nguồn. Nghiệm thu phát hành còn phụ thuộc kết quả build và kiểm tra trên các nền tảng mục tiêu.

## Quyết định và thay đổi M1 ban đầu

- GAP-02: mặc định số chuỗi dựa trên số đội phân biệt; cấu hình bốn người hai đội mới cần hai chuỗi. Các save offline hiện có dùng `encodeDefaults = true`, do đó `sequenceToWin` được lưu tường minh và giữ nguyên khi đọc. Dữ liệu do bên khác tạo mà bỏ trường này sẽ nhận mặc định mới; chưa có bằng chứng đó là định dạng save của ứng dụng.
- GAP-03: xử thua chọn đội khác đội người thua; phòng online hiện tại vẫn chỉ hỗ trợ hai người. Test lựa chọn đội bốn ghế không thay thế test phòng 2v2 thực.
- Kiểm tra ID người chơi riêng biệt trước khi chia bài để tránh ghi đè hand khi hai `Player` khác nhau cùng ID. Chưa áp điều kiện ghế/đội của Alliance vào các mode cũ.
- GAP-09/GAP-14: hướng dẫn mô tả đúng ngoại lệ Thiên Phạt và đổi bài chết tiêu thụ lượt; không đổi luật engine.
- Desktop lưu ván Classic/Tactical trong `~/.fivelinks/offline-game.json` vì JSON đầy đủ vượt giới hạn của Java Preferences. Khi chưa có tệp, app vẫn đọc khóa lưu cũ. Ghi vào tệp tạm trước khi thay bản lưu.

## Alliance cục bộ

- `AllianceEngine` nhận một `AllianceTurn` gồm bản nháp góp và nước chính. Khi cả hai hợp lệ, reducer trả state mới và một nhóm sự kiện. Khi bị từ chối, reducer chỉ trả mã lỗi.
- `AllianceMatch` giữ version luật, version state, túi Tiếp sức, kết quả, timeout và lịch sử lặp thế. `GameState` tiếp tục là định dạng lưu của Classic/Tactical. Màn Alliance cục bộ giữ ván trong phiên đang mở và chưa có lưu giữa ván hoặc đồng hồ đếm ngược.
- Bắt đầu qua **Liên minh 2v2 · Chơi cục bộ** ở menu. Mỗi người bấm mở bài khi nhận thiết bị. Chọn lá góp nếu muốn, rồi chọn lá đánh và ô đích. Nước ghép có thể dùng lá công khai của đồng đội hoặc bài trên tay theo loại nước đã chọn.
- Trên Windows chạy `.\gradlew.bat :app:desktopApp:run` từ thư mục gốc để mở app.
- **Tập ghép Tiếp sức tạo hai chuỗi** mở thế cờ dựng sẵn. Mở bài Đỏ 2, chọn 9♥, chọn **Tiếp sức đặt quân**, đánh ở giao điểm hàng 5 cột 5 và chốt lượt. Bài tập dùng cùng reducer và luật dò chuỗi với ván tự do.
- Timeout nhận version lượt từ phía gọi. Mốc 60 giây và ngưỡng ba lượt hết giờ là mặc định Alliance v0 để tích hợp với đồng hồ server. Reconnect và clock server thuộc M2.

## Danh tính và kết quả

- GAP-04: các profile store lưu `publicPlayerId` nhận từ `Welcome` cạnh credential dành cho reconnect. Profile cũ chỉ có token sẽ lấy phiên khách mới vào lần kết nối tiếp theo. Tên hiển thị được giữ.
- GAP-05: app không gửi kết quả tự khai. `GET /api/leaderboard/verified` đọc bảng riêng `verified_leaderboard`. Hai endpoint leaderboard và sync cũ trả `410 Gone`. Bảng cũ được giữ nguyên trong DB và không xuất qua API mới.
- Màn xếp hạng của app mới cần server có route `/api/leaderboard/verified`. Khi kết nối server cũ, màn này báo lỗi tải. Chơi Liên minh cục bộ vẫn mở được từ menu.
- Khi bật PostgreSQL, danh tính khách có public ID bền vững và credential được lưu dưới dạng SHA-256. Màn **Replay và thử thách** hiển thị thắng/thua/hòa từ kết quả 2v2 đã commit. Những ván máy chủ hủy và ván cả phòng bỏ dở được giữ trong lịch sử, nằm ngoài thống kê. Alliance chạy thường với thống kê xác minh riêng.

## Alliance online trong M2

- Sảnh **Online → Tạo phòng Liên minh 2v2** mở khi máy chủ hỗ trợ giao thức 1.2. Bốn người vào bằng mã phòng, có thể chuyển sang ghế trống, rồi bấm sẵn sàng. Chủ phòng bắt đầu khi cả bốn người đã kết nối và sẵn sàng. Nếu chủ phòng rời hoặc mất kết nối ở sảnh chờ, quyền chủ phòng chuyển sang một người còn kết nối.
- Các thay đổi dùng trường mở rộng tương thích trong 1.2. Server chỉ gửi các message Alliance cho client đã báo hỗ trợ 1.2. Các phòng 1v1 vẫn dùng message và luồng bắt đầu hiện có.
- Client gửi một action có `matchId`, `commandId` và phiên bản lượt. Server kiểm tra biên nhận đã ghi trước khi xét lượt cũ, kể cả sau khi tái đấu. Trong RAM, phòng giữ biên nhận của ván hiện tại và ván ngay trước đó. App giữ cùng mã thao tác khi gửi lại sau kết nối lại.
- Snapshot của mỗi người chỉ có tay bài của họ. Bàn, ô Tiếp sức, số lá, thông tin kết nối và kết quả được cập nhật theo server. Đồng hồ server xử lý nước đến sát hạn, hết giờ và mất kết nối. Tái đấu cần đủ bốn người xác nhận và dùng mã trận mới.
- Danh tính khách và thống kê được đọc từ PostgreSQL khi cấu hình kết nối. Qua restart, người chơi lấy lại danh tính và lịch sử trận. Máy chủ đánh dấu ván đang chơi khi restart là no-contest.
- Chạy lại các ca online bằng `./gradlew :server:test --tests "*AllianceRoomTest" --tests "*OnlineWebSocketTest"`. Test WebSocket đi từ tạo phòng tới kết quả với bốn kết nối. Các test phòng dùng đồng hồ mô phỏng để đi qua hạn lượt, reconnect và tái đấu.

## Lưu trận Liên minh

- Đặt `ALLIANCE_DATABASE_JDBC_URL`, `ALLIANCE_DATABASE_USER` và `ALLIANCE_DATABASE_PASSWORD` cho Ktor để bật journal PostgreSQL. Dùng một database riêng cho môi trường thử. Server áp tuần tự V001 đến V005 khi mở kết nối. Khi đã cấu hình journal, lỗi mở database làm server từ chối khởi động. Nếu bỏ biến JDBC, Liên minh chạy ở chế độ trong bộ nhớ, có thể chơi và xem trực tiếp.
- Server ghi deal ban đầu, snapshot riêng theo phiên bản, nhóm sự kiện, biên nhận thao tác và kết quả cuối vào các bảng `alliance_*`. Tất cả dữ liệu của một lần ghi được commit trong cùng transaction. Server trả biên nhận đã chấp nhận sau commit. Mỗi phòng chỉ thực hiện một lần ghi tại một thời điểm. Thao tác JDBC chạy ngoài mutex registry để phòng khác vẫn xử lý được lượt.
- Một write ID được giữ nguyên qua lỗi kết nối và thử lại. Biên nhận giao thức vẫn được tra theo mã trận, mã người chơi và mã thao tác. Nếu phiên bản trong database mâu thuẫn với server, phòng đóng thay vì công bố state chưa được lưu.
- Mỗi database chỉ có một server sở hữu journal. Khi tiến trình mới lấy quyền, các trận đang chạy của tiến trình trước được đánh dấu `ABORTED_SERVER`, không có đội thắng. Snapshot và sự kiện đã commit vẫn được giữ. Phiên bản này chưa khôi phục ghế hoặc tiếp tục đồng hồ cũ.
- Snapshot đầy đủ chứa tay bài và thứ tự deck, nằm trong kho dữ liệu riêng của máy chủ. API replay xuất theo danh sách trường công khai và thêm tay bài của chính người xem khi xác thực bằng credential người tham gia. Khi người tham gia chọn công khai replay, người có link thấy góc nhìn công khai.
- Test JDBC chỉ chạy khi trỏ `ALLIANCE_TEST_JDBC_URL` tới PostgreSQL cô lập tại `127.0.0.1`. Có thể chạy riêng bằng `./gradlew :server:test --tests "*PostgresAllianceJournalTest"`.

## M3 và M4

- Giao thức 1.3 thêm khán giả. Chủ phòng bật quyền xem trước khi tạo. Khán giả dùng mã hoặc link xem, có thể vào khi trận đã bắt đầu và nhận lại bàn cùng các sự kiện gần đây khi kết nối lại. Bản chiếu có số lá nhưng không có giá trị tay bài, deck order, seed hay credential.
- Link Web dùng query `?room=CODE`, `?watch=CODE`, `?replay=UUID` hoặc `?challenge=UUID`. QR phòng được tạo ngay trong trình duyệt bằng thư viện đóng gói cục bộ. Android và iOS có đường dẫn `fivelinks://open` cho nút mở ứng dụng. Nếu thiếu địa chỉ Web chia sẻ trên native, người chơi có thể sao chép mã.
- Replay có xem theo mốc, phát, tạm dừng, đổi tốc độ và nhảy tới chuỗi hoặc Tiếp sức. Hai góc nhìn dùng dữ liệu đã lưu theo version và hiển thị nguyên nhân khi máy chủ hủy ván.
- Tạo thử thách từ nước của mình sau trận qua replay cá nhân. Máy chủ kiểm tra biên nhận, lấy thế cờ ngay trước nước chính và kiểm tra nước gốc đạt mục tiêu. Người chơi khác có thể dùng bất kỳ nước hợp lệ nào đạt mục tiêu. Lời giải gốc chỉ được trả khi yêu cầu xem. Tiến trình ba bài luyện tập và thử thách đã giải lưu trên thiết bị.
- Đấu loạt cố định bốn ghế, luân phiên người đi đầu và kết thúc khi một đội đạt hai ván thắng. Ván hòa được đấu lại. Nếu một người rời hoặc bị xử thua vì mất kết nối, loạt kết thúc sau khi chốt kết quả ván hiện tại. Mỗi ván có replay riêng và cùng mã loạt trong lịch sử.
- Tùy chọn **Giảm chuyển động** giữ bàn tĩnh và bỏ hiệu ứng chuyển màn. Ô bàn xem vẫn có mô tả cho trình đọc màn hình và không còn được đánh dấu như nút thao tác. Replay và màn xem không phát lại âm thanh hoặc rung khi di chuyển giữa mốc.
- `/metrics` ghi số lần xem, nối lại, xuất replay, đăng/xem lời giải thử thách và tổng thời gian commit journal. Các số liệu là bộ đếm tổng hợp, không mang ID người chơi, tay bài hoặc token.

## Kịch bản nghiệm thu

1. Bật PostgreSQL cục bộ và chạy Ktor. Mở Web hoặc các app đã cấu hình cùng máy chủ. Tạo phòng 2v2, bật quyền xem và đấu loạt.
2. Mở QR/link mời bằng hồ sơ khác. Bốn người sẵn sàng. Kết nối khán giả thứ năm bằng link xem và đối chiếu bàn, lượt, đồng hồ, số lá qua một lượt Tiếp sức.
3. Tạm ngắt một thiết bị rồi kết nối lại trước hạn. Đối chiếu ghế, tay bài của thiết bị đó, đồng hồ và số lá trước/sau. Kết thúc ván, đi tiếp một ván nếu đang chơi loạt.
4. Mở replay cá nhân từ kết quả. Chọn mốc chính mình hoàn thành chuỗi. Đăng thử thách với xác nhận chia sẻ tay bài, mở link trong cửa sổ riêng, thử một nước sai, tìm một nước đạt mục tiêu rồi xem lời giải.
5. Công khai replay và mở link qua cửa sổ riêng. Kiểm tra góc nhìn chỉ có dữ liệu công khai. Dùng tài khoản khác tải replay cá nhân của mình rồi đối chiếu tay bài của từng người.

## Gate

- PASSED cho `:core:jvmTest`, `:app:shared:jvmTest` và `:server:test` trên Windows với JDK 21 và Gradle 9.1.0. Báo cáo XML ghi nhận 181 test đạt, không có test bị bỏ qua. Các ca gồm ván Liên minh từ sảnh đến kết quả qua bốn WebSocket, hết giờ tại hạn chót, gửi lại thao tác sau reconnect và tái đấu, cùng phép thử một phòng vẫn tiến được khi phòng khác chờ ghi. `:app:desktopApp:jvmJar` đã qua ở M1.
- PASSED trên PostgreSQL 18.3 cục bộ với cụm thử sạch. Đã kiểm tra áp migration, chống hai writer, ghi lặp không nhân đôi, rollback khi trùng biên nhận, đọc lại checkpoint và chính sách `ABORTED_SERVER` sau restart. Chưa chạy migration trên môi trường triển khai.
- PASSED cho biên dịch Web qua `:app:webApp:compileKotlinJs :app:webApp:compileKotlinWasmJs`.
- PASSED cho biên dịch Android Debug qua `:app:androidApp:compileDebugKotlin`.
- PASSED cho kiểm tra Android qua USB ngày 02/12/2026 trên Samsung SM-A245F, Android 16. Đóng gói bằng `:app:androidApp:assembleDebug` và cài song song dưới mã gói `.allianceqa`. Bài tập ghép 9♥ với 9♣ tại hàng 5, cột 5 hiển thị Đỏ thắng 2–0, ô Tiếp sức trống và bộ bài giảm từ 80 xuống 78. Trong ván mới, 5♣ chỉ xuất hiện ở ô Tiếp sức sau khi chốt nước 7♠. Lượt chuyển sang Xanh 1 với tay bài được che. Sau khi mở bài, đưa app xuống nền rồi mở lại, tay bài lại được che và bàn cờ giữ nguyên.
- BLOCKED cho kiểm tra tay trên giao diện Desktop trong phiên này. App đã khởi động, nhưng cả hai công cụ điều khiển Windows đều không kết nối được.
- Chờ xác minh luồng online trên thiết bị khi người dùng báo đã kết nối USB. Kiểm tra Android trước đó đi qua bài tập và lượt đầu của ván cục bộ. iOS chưa được build trên macOS.
- PASSED cho truy cập replay và thử thách qua HTTP với PostgreSQL 18.3 trên Windows. 183 bài JVM đạt, gồm V002–V005, 5 WebSocket, kiểm tra hồ sơ sau restart, match theo loạt và lời giải riêng. Kiểm tra tương tác Web và bằng chứng thiết bị được ghi riêng theo kết quả thực tế.
- PASSED cho build, cài song song và mở Android QA mới qua USB ngày 02/12/2026 trên Samsung Galaxy A24. `:app:androidApp:assembleDebug` thành công, ADB xác nhận `MainActivity` ở foreground và ảnh `.gradle/alliance-phone-qa/m4-launch.png` ghi nhận tùy chọn Giảm chuyển động. Luồng xem trận và replay online trên Android chưa được xác minh trong lần chạy này vì máy chủ thử nghiệm chưa sẵn sàng.
- PENDING_HUMAN_VALIDATION cho cân bằng và trải nghiệm một ván Liên minh với bốn người.
