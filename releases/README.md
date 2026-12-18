# MMCER 版本归档

[公开发行版](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases)提供可下载的 JAR。[构建索引](modular-machinery-reborn/README.md)还包含开发版本，索引中的部分版本仅保留说明和校验记录。

## 核对下载文件

把同一版本的 JAR 与 `SHA256.txt` 放在一起。不要改动文件名，早期构建使用下划线，后期使用连字符。

- Linux 在此目录执行 `sha256sum -c SHA256.txt`。
- Windows PowerShell 执行 `Get-FileHash -Algorithm SHA256 -LiteralPath .\modular-machinery-reborn-0.128.2.jar`，将文件名替换为实际版本。与校验文件首列逐位比对，大小写不限。

校验值按留存的正式包计算。补录历史校验值只能确认文件内容，实际测试范围以对应的版本记录为准。
