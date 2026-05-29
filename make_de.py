import os

de_xml = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">LocAwake</string>
    <string name="title_home">Profil</string>
    <string name="title_map">Karte</string>
    <string name="title_alarms">Alarme</string>

    <string name="action_settings">Einstellungen</string>
    <string name="action_about">Über</string>
    <string name="action_edit">Bearbeiten</string>
    <string name="action_edit_profile">Profil bearbeiten</string>
    <string name="action_delete">Löschen</string>
    <string name="delete_alarm_title">Alarm löschen</string>
    <string name="delete_alarm_message">Alarm \\"%1$s\\" löschen? Diese Aktion kann nicht rückgängig gemacht werden.</string>
    <string name="delete">Löschen</string>
    <string name="cancel">Abbrechen</string>
    <string name="alarm_deleted">Alarm gelöscht</string>

    <string name="alarm_arrived_title">Sie sind da!</string>
    <string name="alarm_arrived_generic">Ihr Standort-Alarm wurde ausgelöst.</string>
    <string name="alarm_arrived_message">Sie haben %1$s erreicht</string>
    <string name="alarm_dismiss">Alarm deaktivieren</string>

    <string name="login_subtitle">Standort-Alarme, wenn Sie sie am meisten brauchen</string>
    <string name="email">E-Mail</string>
    <string name="password">Passwort</string>
    <string name="login">Einloggen</string>
    <string name="register">Konto erstellen</string>
    <string name="register_title">Konto erstellen</string>
    <string name="register_prompt">Sie haben noch kein Konto? Registrieren</string>
    <string name="login_prompt">Bereits ein Konto? Einloggen</string>
    <string name="confirm_password">Passwort bestätigen</string>
    <string name="action_sign_out">Abmelden</string>
    <string name="login_error">Fehler beim Einloggen</string>
    <string name="register_error">Fehler bei der Registrierung</string>
    <string name="password_mismatch">Passwörter stimmen nicht überein</string>

    <string name="profile_email_label">E-Mail:</string>
    <string name="action_delete_account">Konto löschen</string>
    <string name="dialog_sign_out_title">Abmelden</string>
    <string name="dialog_sign_out_message">Möchten Sie sich wirklich abmelden?</string>
    <string name="dialog_delete_account_title">Konto löschen</string>
    <string name="dialog_delete_account_message">Möchten Sie Ihr Konto wirklich löschen? Diese Aktion ist unwiderruflich.</string>
    <string name="delete_account_error">Fehler beim Löschen des Kontos</string>

    <string name="profile_name_hint">Vorname</string>
    <string name="profile_last_name_hint">Nachname</string>
    <string name="action_save_changes">Änderungen speichern</string>
    <string name="profile_updated">Profil aktualisiert</string>
    <string name="profile_update_error">Fehler beim Speichern des Profils</string>

    <string name="settings_theme_title">App-Thema</string>
    <string name="theme_system">Systemstandard</string>
    <string name="theme_light">Hell</string>
    <string name="theme_dark">Dunkel</string>
    <string name="settings_language_title">App-Sprache</string>
    <string name="language_hint">Sprache auswählen</string>
    <string name="lang_es">Spanisch</string>
    <string name="lang_en">Englisch</string>
    <string name="lang_fr">Französisch</string>
    <string name="lang_pt">Portugiesisch</string>
    <string name="lang_uk">Ukrainisch</string>
    <string name="lang_de">Deutsch</string>

    <string name="welcome_message">Willkommen bei LocAwake</string>
    <string name="change_photo">Foto ändern</string>
    <string name="config_alarm_title">Alarm konfigurieren</string>
    <string name="place_name">Ortsname</string>
    <string name="alarm_radius">Warnradius (Meter)</string>
    <string name="alarm_active">Aktiv</string>
    <string name="save_config">Konfiguration speichern</string>
    <string name="alarm_radius_format">Radius: %1$dm</string>
    <string name="alarm_created_format">Erstellt am %1$s</string>
    <string name="search_place_hint">Ort suchen</string>

    <string name="support_email">kevinj05246@gmail.com</string>
    <string name="action_help">Hilfe</string>
    <string name="help_description_hint">Beschreiben Sie das Problem...</string>
    <string name="help_attach">Screenshots anhängen</string>
    <string name="help_send">Bericht per E-Mail senden</string>
    <string name="help_sending">Bericht wird gesendet...</string>
    <string name="help_success">Bericht erfolgreich gesendet.</string>
    <string name="help_error">Fehler beim Senden des Berichts.</string>
    
    <string name="bot_email">error.report.locawake.velkev@gmail.com</string>
    <string name="bot_password">zwggjdxxphyrfbyc</string>
</resources>
"""

os.makedirs('app/src/main/res/values-de', exist_ok=True)
with open('app/src/main/res/values-de/strings.xml', 'w', encoding='utf-8') as f:
    f.write(de_xml)

# Update FR
try:
    with open('app/src/main/res/values-fr/strings.xml', 'r', encoding='utf-8') as f: text_fr = f.read()
    if 'lang_de' not in text_fr:
        text_fr = text_fr.replace('<string name="lang_uk">Ukrainien</string>', '<string name="lang_uk">Ukrainien</string>\n    <string name="lang_de">Allemand</string>')
        with open('app/src/main/res/values-fr/strings.xml', 'w', encoding='utf-8') as f: f.write(text_fr)
except: pass

# Update PT
try:
    with open('app/src/main/res/values-pt/strings.xml', 'r', encoding='utf-8') as f: text_pt = f.read()
    if 'lang_de' not in text_pt:
        text_pt = text_pt.replace('<string name="lang_uk">Ucraniano</string>', '<string name="lang_uk">Ucraniano</string>\n    <string name="lang_de">Alemão</string>')
        with open('app/src/main/res/values-pt/strings.xml', 'w', encoding='utf-8') as f: f.write(text_pt)
except: pass

# Update UK
try:
    with open('app/src/main/res/values-uk/strings.xml', 'r', encoding='utf-8') as f: text_uk = f.read()
    if 'lang_de' not in text_uk:
        text_uk = text_uk.replace('<string name="lang_uk">Українська</string>', '<string name="lang_uk">Українська</string>\n    <string name="lang_de">Німецька</string>')
        with open('app/src/main/res/values-uk/strings.xml', 'w', encoding='utf-8') as f: f.write(text_uk)
except: pass
