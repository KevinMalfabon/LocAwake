import os
import re

svg_files = [
    r"C:\Users\kevin\Downloads\account_circle_24dp_000000_FILL0_wght400_GRAD0_opsz24.svg",
    r"C:\Users\kevin\Downloads\map_24dp_000000_FILL0_wght400_GRAD0_opsz24.svg",
    r"C:\Users\kevin\Downloads\notifications_24dp_000000_FILL0_wght400_GRAD0_opsz24.svg"
]
out_names = [
    r"ic_nav_account.xml",
    r"ic_nav_map.xml",
    r"ic_nav_notifications.xml"
]

template = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="960"
    android:viewportHeight="960">
    <path
        android:fillColor="@color/colorPrimary"
        android:pathData="{0}"/>
</vector>"""

for svg, out in zip(svg_files, out_names):
    if not os.path.exists(svg): 
        print("Missing:", svg)
        continue
    with open(svg, 'r', encoding='utf-8') as f:
        content = f.read()
    match = re.search(r'd="([^"]+)"', content)
    if match:
        pathData = match.group(1)
        out_path = os.path.join(r"app\src\main\res\drawable", out)
        with open(out_path, 'w', encoding='utf-8') as f:
            f.write(template.format(pathData))
        print("Written:", out_path)
    else:
        print("No path found in:", svg)
