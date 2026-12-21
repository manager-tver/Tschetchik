#!/usr/bin/env python3
"""Report native libraries inside an APK and their ELF segment alignment.

Used in CI to detect 16 KB page-size problems (misaligned .so files crash
on load on Android 15+ devices with 16 KB pages).
"""
import struct
import sys
import zipfile


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: check_apk_libs.py <apk>")
        return 2
    zf = zipfile.ZipFile(sys.argv[1])
    libs = [n for n in zf.namelist() if n.endswith(".so")]
    if not libs:
        print("APKLIB: no native .so libraries")
        return 0
    with open(sys.argv[1], "rb") as fh:
        raw = fh  # seekable file object shared with ZipFile parsing
        for name in libs:
            info = zf.getinfo(name)
            data = zf.read(name)
            aligns = []
            if data[:4] == b"\x7fELF" and data[4] == 2:  # 64-bit ELF
                phoff = struct.unpack_from("<Q", data, 32)[0]
                phentsize, phnum = struct.unpack_from("<HH", data, 54)
                for i in range(phnum):
                    off = phoff + i * phentsize
                    if struct.unpack_from("<I", data, off)[0] == 1:  # PT_LOAD
                        aligns.append(struct.unpack_from("<Q", data, off + 48)[0])
            # data offset of the entry inside the zip archive
            raw.seek(info.header_offset)
            header = raw.read(30)
            fn_len, extra_len = struct.unpack_from("<HH", header, 26)
            data_offset = info.header_offset + 30 + fn_len + extra_len
            print(
                f"APKLIB: {name} compress_type={info.compress_type} "
                f"zip_data_offset_mod16k={data_offset % 16384} "
                f"elf_load_align={[hex(a) for a in aligns]}"
            )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
