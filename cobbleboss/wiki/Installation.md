# Installation

Trang nay huong dan cai Cobblemon Alpha Boss tren server Fabric.

## Yeu cau

Server can co:

- Minecraft `1.21.1`
- Java `21` tro len
- Fabric Loader `0.16.5` tro len
- Fabric API dung voi Minecraft `1.21.1`
- Fabric Language Kotlin
- Cobblemon `1.7.3+1.21.1` hoac moi hon trong dong `1.21.1`
- `cobbleboss-1.0.0.jar`

## Cai dat tren server

1. Build mod:

```powershell
.\gradlew.bat build
```

2. Lay file jar:

```text
build/libs/cobbleboss-1.0.0.jar
```

3. Copy jar vao thu muc server:

```text
server/mods/cobbleboss-1.0.0.jar
```

4. Dam bao thu muc `mods/` cua server co du cac mod phu thuoc:

```text
fabric-api
fabric-language-kotlin
cobblemon
cobbleboss
```

5. Start server. Lan dau chay, mod se tao file config:

```text
config/cobbleboss.json
```

## Luu y ve Kotlin adapter

Entrypoint cua mod la Kotlin `object`, nen `fabric.mod.json` dung Kotlin language adapter:

```json
{
  "adapter": "kotlin",
  "value": "com.example.cobbleboss.CobbleBossMod"
}
```

Neu server thieu `fabric-language-kotlin`, server co the crash khi load entrypoint.

## Cap nhat jar

Khi cap nhat mod:

1. Stop server.
2. Thay jar cu trong `mods/` bang jar moi.
3. Start server lai.
4. Neu config da ton tai, mod se ghi lai file config va bo sung field mac dinh con thieu.
