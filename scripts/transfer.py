"""Lossless transport for the signed full APK. Regenerate PCM locally, keep all other bytes."""
import argparse
import hashlib
import pathlib
import struct
import tempfile
import zipfile


CUES = 42
CUE_BYTES = 44 + 48000 * 4 * 123
MIN_SIZE = 1 << 30


def copy(source, output, size, digest):
    while size > 0:
        data = source.read(min(size, 1 << 20))
        if not data:
            raise ValueError("Truncated input")
        output.write(data)
        digest.update(data)
        size -= len(data)


def score_offsets(apk):
    ranges = []
    with zipfile.ZipFile(apk) as archive, apk.open("rb") as src:
        for index in range(CUES):
            item = archive.getinfo(f"assets/score/{index}.wav")
            if item.compress_type != zipfile.ZIP_STORED or item.file_size != CUE_BYTES:
                raise ValueError(f"Bad music asset {index}")
            src.seek(item.header_offset + 26)
            name, extra = struct.unpack("<HH", src.read(4))
            start = src.tell() + name + extra
            ranges.append((start, index))
        for bank in range(6):
            for band in range(8):
                item = archive.getinfo(f"assets/flares/{bank}_{band}.flare")
                if item.file_size != 2 << 20 or item.compress_type != zipfile.ZIP_STORED:
                    raise ValueError(f"Bad effects asset {item.filename}")
    return sorted(ranges)


def pack(apk, target):
    size = apk.stat().st_size
    if size < MIN_SIZE:
        raise ValueError("Missing full offline content")
    ranges = score_offsets(apk)
    digest = hashlib.sha256()
    with apk.open("rb") as src, target.open("xb") as out:
        out.write(b"AV20")
        for start, index in ranges:
            length = start - src.tell()
            out.write(struct.pack("<QI", length, index))
            copy(src, out, length, digest)
            digest.update(src.read(CUE_BYTES))
        copy(src, out, size - src.tell(), digest)
        out.write(digest.digest())
    print(f"Full APK: {size} bytes, SHA-256 {digest.hexdigest()}")


def restore(transfer, score, target):
    if target.exists():
        raise FileExistsError(target)
    digest = hashlib.sha256()
    with tempfile.TemporaryDirectory(dir=target.parent) as tmp, transfer.open("rb") as src:
        if src.read(4) != b"AV20":
            raise ValueError("Unknown format")
        output = pathlib.Path(tmp) / "game.apk"
        remaining = set(range(CUES))
        with output.open("wb") as out:
            for _ in range(CUES):
                length, index = struct.unpack("<QI", src.read(12))
                remaining.remove(index)
                copy(src, out, length, digest)
                with (score / f"{index}.wav").open("rb") as cue:
                    copy(cue, out, CUE_BYTES, digest)
            copy(src, out, transfer.stat().st_size - src.tell() - 32, digest)
            if src.read(32) != digest.digest():
                raise ValueError("APK checksum mismatch. Check score revision and JDK.")
        print(f"Restored {output.stat().st_size} bytes, SHA-256 {digest.hexdigest()}")
        output.rename(target)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source", type=pathlib.Path)
    cli.add_argument("target", type=pathlib.Path)
    cli.add_argument("--score", type=pathlib.Path, help="restore using this folder of generated WAV files")
    args = cli.parse_args()
    if args.score:
        restore(args.source, args.score, args.target)
    else:
        pack(args.source, args.target)
