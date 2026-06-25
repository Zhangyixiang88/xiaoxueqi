import os, glob
import xml.etree.ElementTree as ET

project = r'd:\zhuomian\小学期设计\ppt-master-main\projects\ppt169_scratch_micro_classroom_ppt169_20260622\svg_output'
icons = {
    'tabler-filled/users': 'tabler-filled/user',
    'tabler-filled/rocket': 'tabler-filled/sparkles',
    'tabler-filled/chart-bar': 'tabler-filled/chart-pie',
    'tabler-filled/target': 'tabler-filled/compass',
}

for fpath in sorted(glob.glob(os.path.join(project, '*.svg'))):
    fn = os.path.basename(fpath)
    with open(fpath, 'r', encoding='utf-8') as f:
        content = f.read()

    for old, new in icons.items():
        content = content.replace(old, new)

    # Replace code icon (be careful with the quote)
    content = content.replace('tabler-filled/code"', 'tabler-filled/code-circle"')

    with open(fpath, 'w', encoding='utf-8') as f:
        f.write(content)

    # Verify XML validity
    try:
        ET.fromstring(content)
        print(f'  [OK] {fn}')
    except Exception as e:
        print(f'  [FAIL] {fn}: {e}')

print('\nDone!')
