import os
import re

# XML Update helper
def add_strings(folder, tags):
    path = f"app/src/main/res/{folder}/strings.xml"
    if not os.path.exists(path): return
    with open(path, "r", encoding="utf-8") as f: content = f.read()

    for k, v in tags.items():
        if f'name="{k}"' not in content:
            content = content.replace('</resources>', f'    <string name="{k}">{v}</string>\n</resources>')
            
    with open(path, "w", encoding="utf-8") as f: f.write(content)

# 1. Add missing strings across directories
add_strings("values", {
    "toast_photo_updated": "Foto actualizada",
    "toast_photo_selected": "Foto seleccionada. Recuerda guardar cambios."
})

add_strings("values-en", {
    "action_edit_profile": "Edit Profile",
    "toast_photo_updated": "Photo updated",
    "toast_photo_selected": "Photo selected. Remember to save changes."
})

add_strings("values-fr", {
    "action_edit_profile": "Modifier le Profil",
    "toast_photo_updated": "Photo mise à jour",
    "toast_photo_selected": "Photo sélectionnée. Pensez à enregistrer."
})

add_strings("values-pt", {
    "action_edit_profile": "Editar Perfil",
    "toast_photo_updated": "Foto atualizada",
    "toast_photo_selected": "Foto selecionada. Lembre-se de salvar."
})

add_strings("values-uk", {
    "action_edit_profile": "Редагувати профіль",
    "toast_photo_updated": "Фото оновлено",
    "toast_photo_selected": "Фото вибрано. Не забудьте зберегти."
})

add_strings("values-de", {
    "toast_photo_updated": "Foto aktualisiert",
    "toast_photo_selected": "Foto ausgewählt. Denken Sie daran zu speichern."
})

# 2. Patch Java Hardcoded Toasts
home_path = "app/src/main/java/com/cloudecode/locawake/ui/home/HomeFragment.java"
with open(home_path, "r", encoding="utf-8") as f: home_code = f.read()
home_code = home_code.replace('"Foto actualizada"', 'getString(R.string.toast_photo_updated)')
with open(home_path, "w", encoding="utf-8") as f: f.write(home_code)

sheet_path = "app/src/main/java/com/cloudecode/locawake/ui/home/EditProfileSheet.java"
with open(sheet_path, "r", encoding="utf-8") as f: sheet_code = f.read()
sheet_code = sheet_code.replace('"Foto seleccionada. Recuerda guardar cambios."', 'getString(R.string.toast_photo_selected)')
with open(sheet_path, "w", encoding="utf-8") as f: f.write(sheet_code)

# 3. Patch layout_edit_profile_sheet
layout_path = "app/src/main/res/layout/dialog_edit_profile.xml"
with open(layout_path, "r", encoding="utf-8") as f: l_code = f.read()
l_code = l_code.replace('android:textColor="@color/colorError"', 'android:textColor="@color/colorSecondary"\n        android:alpha="0.8"')
with open(layout_path, "w", encoding="utf-8") as f: f.write(l_code)

print("Patcher script complete.")
