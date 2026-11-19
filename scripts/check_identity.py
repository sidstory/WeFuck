#!/usr/bin/env python3
"""Check package, JNI, native artifact and module identity without Android tools."""

import pathlib
import re
import subprocess
import tomllib
import xml.etree.ElementTree as ET


ROOT = pathlib.Path(__file__).resolve().parents[1]


def read(name):
    return (ROOT / name).read_text()


def main():
    catalog = tomllib.loads(read("gradle/libs.versions.toml"))
    assert catalog["versions"]["namespace"] == "com.smice.wefuck"
    workspace = tomllib.loads(read("Cargo.toml"))
    for member in workspace["workspace"]["members"]:
        manifest = ROOT / member / "Cargo.toml"
        assert manifest.is_file(), manifest
        tomllib.loads(manifest.read_text())
    lock = tomllib.loads(read("Cargo.lock"))
    packages = {p["name"] for p in lock["package"]}
    assert {"wefuck-native", "wefuck-zygisk"} <= packages
    ET.parse(ROOT / "app/src/main/AndroidManifest.xml")

    for source in (
        "app/src/main/java", "app/src/test/java",
        "libs/common/annotation-scanner/src/main/java",
    ):
        for file in (ROOT / source).rglob("*.kt"):
            match = re.search(r"^package (com\.smice\.wefuck(?:\.[\w.]+)?)", file.read_text(), re.M)
            if match:
                assert file.parent == ROOT / source / match[1].replace(".", "/"), file

    native = read("app/src/main/rust/wefuck-native/src/lib.rs")
    exports = re.findall(r'fn Java_com_smice_wefuck_(\w+)\(', native)
    assert len(exports) == 9, exports
    for export in exports:
        owner, method = export.rsplit("_", 1)
        source = ROOT / "app/src/main/java/com/smice/wefuck" / (owner.replace("_", "/") + ".kt")
        assert source.is_file(), source
        assert re.search(r"external fun " + method + r"\(", source.read_text()), (source, method)

    provider = read("libs/common/annotation-scanner/src/main/resources/META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider").strip()
    assert provider == "com.smice.wefuck.features.FeaturesKspProvider"
    xtask = read("xtask/src/main.rs")
    for value in ('"wefuck-zygisk"', '"wefuck_zygisk"', '"WeFuck"', 'libwefuck_native.so'):
        assert value in xtask, value
    for source in ("wefuck-zygisk/template/config.sh", "wefuck-zygisk/native/src/companion.rs"):
        assert "/data/adb/wefuck_zygisk" in read(source)
    assert 'System.loadLibrary("wefuck_native")' in read("app/src/main/java/com/smice/wefuck/loader/utils/NativeLoader.kt")
    assert 'payload/wefuck.apk' in read("wefuck-zygisk/template/customize.sh")

    for file in (ROOT / "wefuck-zygisk").rglob("*.sh"):
        subprocess.run(["bash", "-n", str(file)], check=True)
    print("OK: package paths, Cargo manifests/lock, 9 JNI exports, KSP provider, payload, module identity and shell syntax")


if __name__ == "__main__":
    main()
