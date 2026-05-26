# APK de POEMAS - Instrucciones de Instalación

## 📱 Archivos APK Disponibles

Hay dos versiones de la app compiladas:

### 1. Versión Debug (Recomendada para pruebas)
- **Archivo**: `app\build\outputs\apk\debug\app-debug.apk`
- **Tamaño**: ~8MB
- **Características**: Incluye logs de depuración, ideal para pruebas

### 2. Versión Release
- **Archivo**: `app\build\outputs\apk\release\app-release-unsigned.apk`
- **Tamaño**: ~7MB
- **Características**: Versión optimizada para producción

## 🔧 Cómo Instalar la APK en tu Android

### Método 1: Transferencia por USB
1. Conecta tu teléfono Android a la computadora vía USB
2. En tu teléfono, activa "Opciones de desarrollador" y "Depuración USB"
3. Copia el archivo `app-debug.apk` a la memoria de tu teléfono
4. En tu teléfono, abre el archivo APK y selecciona "Instalar"

### Método 2: Transferencia por Correo/Cloud
1. Sube el archivo APK a Google Drive, Dropbox o envíalo por correo
2. Descarga el APK en tu teléfono
3. Activa "Fuentes desconocidas" en Ajustes > Seguridad
4. Abre el archivo APK descargado e instala

### Método 3: Wi-Fi Directo (Más rápido)
1. Usa apps como "Send Anywhere" o "SHAREit" para transferir el APK
2. Sigue las instrucciones de la app para la transferencia

## 📝 Cómo Usar la Exportación a Word

### Pasos para Exportar Poemas:

1. **Abre la app POEMAS** en tu Android
2. **Crea o selecciona poemas**:
   - Para crear: Toca el botón "+" flotante
   - Para seleccionar: Mantén presionado un poema en la lista

3. **Exporta a Word**:
   - Selecciona uno o varios poemas (toque largo)
   - Toca el botón de descarga (📥) en la barra superior
   - Elige dónde guardar el archivo Word
   - El archivo se guardará con extensión `.docx`

4. **Encuentra tu archivo**:
   - Se guardará en la carpeta que elegiste (Descargas, Documentos, etc.)
   - El nombre será el título del poema + ".docx"

### Compartir por WhatsApp:
- Selecciona poemas y toca el botón de WhatsApp (📤)
- El texto del poema se formateará automáticamente
- Se abrirá WhatsApp para elegir el contacto

## ✅ Solución de Problemas

### "Archivo no encontrado" al exportar:
- Asegúrate de tener espacio de almacenamiento disponible
- Verifica que hayas otorgado permisos de almacenamiento
- Intenta guardar en una ubicación diferente

### La app no se instala:
- Verifica que "Fuentes desconocidas" esté activada
- Intenta con la versión debug si la release falla
- Reinicia tu teléfono e intenta nuevamente

### Problemas con Apache POI:
- La app ahora usa Apache POI para crear archivos Word reales
- Los archivos son compatibles con Microsoft Word, Google Docs, etc.
- Si hay errores, usa la función de compartir por WhatsApp como alternativa

## 📁 Rutas de los Archivos

```
c:\Users\CAMILO ÁVILA SIERRA\Desktop\APP POEMAS\
├── app\build\outputs\apk\debug\app-debug.apk
├── app\build\outputs\apk\release\app-release-unsigned.apk
└── APK_README.md (este archivo)
```

## 🎯 Características Implementadas

✅ **Creación de poemas** con título, epígrafe, cuerpo y firma  
✅ **Corrección gramatical** automática para mayúsculas  
✅ **Exportación a Word** (.docx) con formato profesional  
✅ **Compartir por WhatsApp** con formato de texto  
✅ **Almacenamiento local** con validación de títulos únicos  
✅ **Interfaz accesible** para personas mayores (70+)  
✅ **Diseño minimalista** con colores poéticos  

## 📞 Soporte

Si tienes problemas con la instalación o la exportación:
1. Verifica que seguiste todos los pasos
2. Prueba con la versión debug primero
3. Los archivos Word ahora se crean con formato real usando Apache POI

¡Disfruta escribiendo y compartiendo tus poemas! 📝✨