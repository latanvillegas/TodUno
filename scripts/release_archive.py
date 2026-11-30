"""ZIP/ELF checks copied from frozen Android Principal Engineer 6.1.1 release_apk.py."""
import re
import struct
import zipfile


def check_elf(data, abi):
    """Check ELF identity and PT_LOAD layout; does not establish runtime compatibility."""
    expected = {'arm64-v8a': (2,183), 'armeabi-v7a': (1,40), 'x86': (1,3), 'x86_64': (2,62)}
    if abi not in expected or len(data)<16 or data[:4]!=b'\x7fELF' or data[5:7]!=b'\x01\x01' or data[4]!=expected[abi][0]:
        raise ValueError('Invalid or unsupported Android ELF identity')
    wide=data[4]==2
    fmt='<'+('HHIQQQIHHHHHH' if wide else 'HHIIIIIHHHHHH')
    phfmt='<'+('IIQQQQQQ' if wide else 'IIIIIIII')
    if len(data)<16+struct.calcsize(fmt): raise ValueError('Truncated ELF header')
    h=struct.unpack_from(fmt,data,16)
    if h[0]!=3 or h[1]!=expected[abi][1] or h[2]!=1: raise ValueError('ELF type, ABI or version mismatch')
    off,entry,count=h[4],h[8],h[9]; size=struct.calcsize(phfmt)
    if off<16+struct.calcsize(fmt) or entry!=size or not 0<count<65535 or off+entry*count>len(data): raise ValueError('Invalid ELF program headers')
    loads=0
    page=16384 if wide else 4096
    for i in range(count):
        x=struct.unpack_from(phfmt,data,off+i*entry)
        if x[0]!=1: continue
        foff,vaddr,filesz,memsz,align=(x[2],x[3],x[5],x[6],x[7]) if wide else (x[1],x[2],x[4],x[5],x[7])
        if align<page or align&(align-1) or (foff-vaddr)%align or filesz>memsz or foff+filesz>len(data): raise ValueError('Incompatible ELF LOAD segment')
        loads+=1
    if not loads: raise ValueError('ELF has no LOAD segments')
    return {'machine':h[1],'load_segments':loads,'minimum_alignment':page}


def inspect_zip(path):
    with zipfile.ZipFile(path) as z:
        names = z.namelist()
        if len(names) != len(set(names)) or 'AndroidManifest.xml' not in names or 'classes.dex' not in names:
            raise ValueError('Invalid APK contents')
        if any(n.startswith('/') or '\\' in n or '..' in n.split('/') for n in names):
            raise ValueError('Unsafe APK entry')
        for info in z.infolist():
            if info.filename.lower().endswith('.so'):
                match=re.fullmatch(r'lib/([^/]+)/[^/]+\.so',info.filename)
                if not match or info.file_size>128*1024*1024: raise ValueError('Invalid or oversized native library entry')
                check_elf(z.read(info),match.group(1))
        if z.testzip() is not None:
            raise ValueError('Corrupt APK entry')
