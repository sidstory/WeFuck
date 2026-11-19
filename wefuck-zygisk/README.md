# WeFuck Zygisk Module

WeFuck can be loaded through Zygisk on a per-Android-user, per-package basis.
The module is disabled for every process immediately after installation.

This is the only supported loader. LSPosed/Xposed is not required and the APK
inside `payload/wefuck.apk` is an internal payload, not a separate release asset.
Magisk must have Zygisk enabled; KernelSU needs a compatible Zygisk implementation.

## Build and install

```sh
./x zygisk build --apk-release --release
```

Install `wefuck-zygisk/release/WeFuck-*-release.zip` in your root manager and reboot.
Enable the desired WeChat instance using the module WebUI, then restart WeChat.
Feature settings are available inside WeChat: 我 → 设置 → WeFuck 设置.
The WebUI only manages injection targets, not feature preferences.

Disable the old WeFuck module in LSPosed before migrating to avoid double injection.

### Without a WebUI

Run the following in a root shell (replace the user ID and package as needed):

```sh
/data/adb/modules/wefuck_zygisk/config.sh refresh
/data/adb/modules/wefuck_zygisk/config.sh list
/data/adb/modules/wefuck_zygisk/config.sh set 0 com.tencent.mm 1
```

Use `0` instead of `1` in the last argument to disable injection. Restart the target
app after changing the selection. Configuration being enabled does not by itself
prove that the Java payload initialized successfully.

## KernelSU WebUI

Open the WeFuck module page in KernelSU to manage injection targets.

- The first page open scans every Android user and adds every installed package
  matching `PackageNames.isWeChat` (`com.tencent.mm*`) as a disabled target.
- Package discovery uses KernelSU's root-shell `exec` API to run
  `/system/bin/pm list users` and `pm list packages --user <id>`; it does not
  use KernelSU's `listPackages` or `getPackagesInfo` APIs.
- Enabling one instance injects its main process and every process named
  `<package>:...` for that same Android user at the next process launch.
- Refresh scans all Android users again, replaces the package membership with
  the current result, preserves switches for surviving rows, and disables newly
  discovered rows. The WebUI intentionally has no manual add or delete action.
