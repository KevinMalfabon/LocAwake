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

## Licencia

Este proyecto es actualmente propietario y no está autorizado para redistribución.
