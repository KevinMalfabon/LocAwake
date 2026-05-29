# LocAwake

LocAwake es una aplicación Android diseñada para usuarios del transporte público que suelen quedarse dormidos o distraerse facilmente durante sus trayectos y perder su parada.

La aplicación utiliza seguimiento de ubicación en tiempo real y servicios en segundo plano para notificar al usuario cuando se aproxima a su destino mediante notificaciones, vibración y alertas superpuestas sobre otras aplicaciones.

---

## Características

* Autenticación de usuarios con Firebase
* Seguimiento de ubicación en segundo plano
* Alarmas basadas en destino
* Alertas superpuestas sobre otras aplicaciones
* Notificaciones y alertas por vibración
* Gestión de perfil de usuario
* Guardado de destinos
* Experiencia enfocada en usuarios del transporte

---

## Tecnologías Utilizadas

* Java
* Android SDK
* Firebase Authentication
* Firebase Firestore / Realtime Database
* Google Maps & Location Services

---

## Permisos Utilizados

LocAwake requiere varios permisos de Android para proporcionar su funcionalidad principal.

### Permisos de Ubicación

* Acceso a ubicación precisa
* Acceso a ubicación en segundo plano

Estos permisos permiten monitorear la ruta del usuario en tiempo real y detectar cuándo el destino seleccionado está próximo.

### Permiso de Superposición

Se utiliza para mostrar alertas importantes sobre otras aplicaciones y asegurar que el usuario vea la alarma incluso mientras utiliza otra app.

### Permiso de Notificaciones

Se utiliza para enviar alertas cuando el usuario se aproxima a su parada.

### Permiso de Vibración

Se utiliza para generar alertas físicas más perceptibles durante una alarma activa.

---

## Manejo de Datos del Usuario

La aplicación puede recopilar y procesar la siguiente información:

* Nombre
* Apellidos
* Correo electrónico
* Credenciales de autenticación gestionadas de forma segura mediante Firebase
* Foto de perfil

Esta información se utiliza exclusivamente para:

* Administración de cuentas
* Autenticación
* Personalización del perfil

LocAwake no vende información personal de los usuarios a terceros.

---

## Seguridad

* Integración con Firebase Authentication
* Manejo seguro de datos en la nube
* Uso mínimo de permisos necesarios
* Servicios en segundo plano optimizados para el ciclo de vida de Android

---

## Estado Actual

LocAwake se encuentra actualmente en una etapa MVP funcional y continúa en desarrollo activo.

### Funciones Planeadas

* Historial de rutas
* Integración con Wear OS
* Viajes compartidos y contactos de confianza

---

## Capturas de pantalla

<img width="1220" height="2712" alt="Pantalla de carga" src="https://github.com/user-attachments/assets/1ba2eacc-0877-47c6-870e-17646a23e68f" />
<img width="575" height="1280" alt="Pin localizado para agregar alarma" src="https://github.com/user-attachments/assets/798c25c3-cc6e-4651-bb2e-13c597f9ac2a" />
<img width="575" height="1280" alt="Alarma agregada" src="https://github.com/user-attachments/assets/559c222a-fad8-41f2-b0f4-b18189304115" />
<img width="575" height="1280" alt="Lista de alarmas" src="https://github.com/user-attachments/assets/5f350935-ebd4-4a4f-af14-7d386790647a" />
<img width="575" height="1280" alt="Alarma desplegada" src="https://github.com/user-attachments/assets/5b43eedc-082c-422e-9fad-51188a691459" />
<img width="575" height="1280" alt="Alarma desplegada 2" src="https://github.com/user-attachments/assets/ce1ba2ee-a6af-4e08-8d90-19a434e55d22" />
<img width="575" height="1280" alt="Perfil del usuario" src="https://github.com/user-attachments/assets/28ddcd8d-f124-4f6d-b303-1ed854ea1974" />
<img width="610" height="1356" alt="Editar perfil" src="https://github.com/user-attachments/assets/4b06a948-a9fa-4eb9-b884-442c9648cf8e" />
<img width="575" height="1280" alt="Configuración de la app" src="https://github.com/user-attachments/assets/6a5969fb-c205-46b0-8f9a-0c403f3bae90" />
<img width="1220" height="2712" alt="Reporte de errores" src="https://github.com/user-attachments/assets/042b1726-4167-4e3e-a0ea-ab73538de7f7" />


---

## Licencia

Este proyecto es actualmente propietario y no está autorizado para redistribución.
