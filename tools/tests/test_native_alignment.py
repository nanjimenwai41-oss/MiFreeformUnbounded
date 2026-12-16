import importlib.util
import io
from pathlib import Path
import struct
import unittest
import zipfile


spec = importlib.util.spec_from_file_location("verify_native", Path(__file__).parents[1] / "verify-native.py")
native = importlib.util.module_from_spec(spec)
spec.loader.exec_module(native)


def elf(alignment=16384, address=0, kind=1):
    data = bytearray(120)
    data[:6] = b"\x7fELF\x02\x01"
    struct.pack_into("<Q", data, 32, 64)
    struct.pack_into("<HH", data, 54, 56, 1)
    struct.pack_into("<IIQQQQQQ", data, 64, kind, 5, 0, address, 0, len(data), len(data), alignment)
    return bytes(data)


class NativeAlignmentTest(unittest.TestCase):
    def test_native_build_type_matches_application_variant(self):
        self.assertEqual("Debug", native.NATIVE_VARIANT_BY_BUILD_TYPE["migrationDebug"])
        self.assertEqual("Release", native.NATIVE_VARIANT_BY_BUILD_TYPE["migration"])

    def test_supports_16kb_and_larger_load_alignment(self):
        for alignment in (16384, 65536):
            native.verify_elf_alignment(elf(alignment))

    def test_rejects_4kb_and_invalid_load_segments(self):
        for data in (elf(4096), elf(24576), elf(address=4096), elf(kind=4), elf()[:-1], b"invalid"):
            with self.subTest(data=data):
                with self.assertRaises((ValueError, struct.error)):
                    native.verify_elf_alignment(data)

    def test_checks_third_party_libraries(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("lib/arm64-v8a/libfreeformnative.so", elf())
            archive.writestr("lib/arm64-v8a/libdependency.so", elf(4096))
        with zipfile.ZipFile(buffer) as archive:
            with self.assertRaisesRegex(ValueError, "libdependency.so.*0x1000"):
                native.verify_apk_alignment(archive)

    def test_compressed_libraries_do_not_require_zip_page_alignment(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("lib/arm64-v8a/libfreeformnative.so", elf())
        with zipfile.ZipFile(buffer) as archive:
            self.assertEqual(1, native.verify_apk_alignment(archive))

    def test_uncompressed_libraries_require_zip_page_alignment(self):
        buffer = io.BytesIO()
        with zipfile.ZipFile(buffer, "w") as archive:
            archive.writestr("lib/arm64-v8a/libfreeformnative.so", elf())
        with zipfile.ZipFile(buffer) as archive:
            with self.assertRaisesRegex(ValueError, "ZIP offset"):
                native.verify_apk_alignment(archive)


if __name__ == "__main__":
    unittest.main()
