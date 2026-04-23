# Commands

Tat ca command yeu cau permission level `2`.

## Spawn boss mac dinh

```text
/alphaboss spawn
```

Spawn mot Alpha Gyarados gan nguoi choi dang chay command.

## Spawn species cu the

```text
/alphaboss spawn <species>
```

Vi du:

```text
/alphaboss spawn charizard
/alphaboss spawn gyarados
/alphaboss spawn lucario
```

Tier se duoc chon ngau nhien theo weight trong config.

## Spawn species voi tier cu the

```text
/alphaboss spawn <species> <tier>
```

Vi du:

```text
/alphaboss spawn gyarados alpha
/alphaboss spawn gyarados elite
/alphaboss spawn gyarados champion
/alphaboss spawn gyarados mythic
```

Dung command nay de test do kho va loot/EXP cua tung tier.

## Force boss tu spawn tu nhien tiep theo

```text
/alphaboss force
```

Lan spawn Pokemon hoang da tu nhien tiep theo neu hop le se bi ep thanh Alpha Boss.

## Loi thuong gap voi command

### Unknown boss tier

Neu go sai tier:

```text
/alphaboss spawn gyarados mythicc
```

Server se bao tier khong hop le. Dung tier co trong config, mac dinh la:

```text
alpha
elite
champion
mythic
```

### Species khong ton tai

Neu species parse that bai, command se bao loi spawn boss. Hay dung ten species Cobblemon hop le, viet khong dau cach.
