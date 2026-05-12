import os
import re

def find_duplicates(file_path):
    keys = {}
    with open(file_path, 'r') as f:
        for line_num, line in enumerate(f, 1):
            line = line.strip()
            if not line or line.startswith('#') or line.startswith('!'):
                continue
            
            # Match key=value or key:value or key (space) value
            match = re.match(r'^([^:=\s]+)\s*[:=\s]\s*(.*)$', line)
            if match:
                key = match.group(1)
                if key in keys:
                    print(f"Duplicate key '{key}' found in {file_path} at line {line_num} (first seen at line {keys[key]})")
                else:
                    keys[key] = line_num

root_dir = r"c:\Users\jprat\OneDrive\Desktop\mindmatrix\majorproject\GramaYatri"
for root, dirs, files in os.walk(root_dir):
    if '.gradle' in dirs:
        dirs.remove('.gradle')
    if 'build' in dirs:
        dirs.remove('build')
        
    for file in files:
        if file.endswith('.properties'):
            find_duplicates(os.path.join(root, file))
