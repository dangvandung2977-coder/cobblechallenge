# Master Ball Limit Addon

Addon server-side cho **Fabric 1.21.1 + Cobblemon 1.7.3**.

## Chức năng
- Mỗi người chơi chỉ được **bắt thành công 3 Pokémon bằng Master Ball**.
- Từ lần thứ 4 trở đi, khi ném Master Ball vào Pokémon, capture sẽ bị chặn.
- Mặc định **refund lại quả ball bị chặn** để không mất oan.
- Có thể bật tính chung cho `ancient_origin_ball` trong config.

## File config
Sau khi chạy server lần đầu, addon sẽ tạo:
- `config/masterballlimit/config.json`
- `config/masterballlimit/players.json`

### `config.json`
```json
{
  "limit": 3,
  "countAncientOriginBall": false,
  "refundBlockedBall": true,
  "limitReachedMessage": "§cBạn đã dùng hết {limit} lần Master Ball.",
  "captureProgressMessage": "§eMaster Ball đã dùng: §f{used}/{limit}"
}
```

## Command
- `/masterballlimit check` — xem số lần bản thân đã dùng
- `/masterballlimit check <player>` — admin xem số lần của người khác
- `/masterballlimit reset <player>` — reset count
- `/masterballlimit set <player> <value>` — set count thủ công
- `/masterballlimit reload` — reload config + data

## Build
Project này dùng **Gradle + Fabric Loom**.

Nếu máy bạn đã có Gradle:
```bash
gradle build
```

Jar output sẽ nằm ở:
```text
build/libs/masterball-limit-addon-1.0.0.jar
```

## Cách cài
1. Build ra jar.
2. Thả jar vào thư mục `mods/` của server Fabric.
3. Đảm bảo server đã có Cobblemon 1.7.3.
4. Khởi động lại server.

## Ghi chú kỹ thuật
Addon này:
- chặn trước khi capture bắt đầu bằng `ThrownPokeballHitEvent`
- tăng bộ đếm sau khi bắt thành công bằng `PokemonCapturedEvent`
- dùng reflection để gọi cơ chế cancel của event Cobblemon vì API cancelable event hiện không lộ setter public trực tiếp trong class `Cancelable`.
