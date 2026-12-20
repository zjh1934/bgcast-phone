#!/usr/bin/env python3
"""从 .aidl 生成接口桩（Java），让测试编译永远和真实 AIDL 一致。用法：gen_aidl_stubs.py <aidl目录> <输出目录>"""
import os, re, sys

src_dir, out_dir = sys.argv[1], sys.argv[2]
for fn in sorted(os.listdir(src_dir)):
    if not fn.endswith('.aidl'):
        continue
    text = open(os.path.join(src_dir, fn), encoding='utf-8').read()
    text = re.sub(r'/\*.*?\*/', '', text, flags=re.S)
    text = re.sub(r'//[^\n]*', '', text)
    pkg = re.search(r'package\s+([\w.]+)\s*;', text).group(1)
    m = re.search(r'(?:oneway\s+)?interface\s+(\w+)\s*\{(.*)\}', text, re.S)
    name, body = m.group(1), m.group(2)
    methods = []
    for stmt in body.split(';'):
        stmt = ' '.join(stmt.split())
        if not stmt:
            continue
        mm = re.match(r'^(?:oneway\s+)?([\w.<>\[\]]+)\s+(\w+)\s*\((.*)\)\s*(?:=\s*\d+)?$', stmt)
        if not mm:
            raise SystemExit('无法解析 AIDL 语句: ' + stmt)
        methods.append('    %s %s(%s) throws android.os.RemoteException;' % (mm.group(1), mm.group(2), mm.group(3)))
    java = ('package %s;\npublic interface %s extends android.os.IInterface {\n%s\n'
            '    abstract class Stub extends android.os.Binder implements %s {\n'
            '        public Stub() {}\n'
            '        public static %s asInterface(android.os.IBinder b) { return null; }\n'
            '        public android.os.IBinder asBinder() { return this; }\n    }\n}\n') % (pkg, name, '\n'.join(methods), name, name)
    d = os.path.join(out_dir, *pkg.split('.'))
    os.makedirs(d, exist_ok=True)
    open(os.path.join(d, name + '.java'), 'w', encoding='utf-8').write(java)
    print('生成接口桩', pkg + '.' + name, '(%d 个方法)' % len(methods))
