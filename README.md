<p align="center">
  <a href="https://github.com/dcg0/DCecuelm327/actions/workflows/security.yml"><img src="https://github.com/dcg0/DCecuelm327/actions/workflows/security.yml/badge.svg" alt="Security checks"></a>
  <a href="https://github.com/dcg0/DCecuelm327/security"><img src="https://img.shields.io/badge/security-policy%20available-brightgreen?logo=github" alt="Security policy available"></a>
</p>

apk descarga directa funcional
https://github.com/dcg0/DCecuelm327/releases

![HC-ELM327 / DC-ELM327](logo/web_hi_res_1280x800.png)

Listo. Convertí y dejé preparado **DC-ELM327** como proyecto Android compilable.

### Resultado

- Proyecto en GitHub: [dcg0/DCecuelm327](https://github.com/dcg0/DCecuelm327)
- Política de seguridad: [SECURITY.md](SECURITY.md).
- APK publicada para descarga: [Descargar androbd-debug.apk](https://github.com/dcg0/DCecuelm327/releases/download/build-1/androbd-debug.apk)
- Release: [DC-ELM327 APK (build-1)](https://github.com/dcg0/DCecuelm327/releases/tag/build-1)
- README actualizado con instrucciones y enlace de descarga: [README actualizado](README.md)

### Validaciones realizadas

- `./gradlew clean assembleDebug` — correcto.
- `./gradlew test` — correcto.
- Compilación y pruebas desde un clon limpio descargado desde GitHub — correcto.
- APK verificada con `apksigner`.
- GitHub Actions configurado para ejecutar pruebas, compilar la APK y publicar el artefacto en cada push o pull request.

También puedes descargar la APK localmente aquí:

[APK compilada DC-ELM327](https://github.com/dcg0/DCecuelm327/releases)

Hash SHA-256:

```text
b597df01dc0d5d3aca55163c8afa2438493835cb45eee6c780ae54bcf1297099
```

La APK publicada es de **debug**, adecuada para pruebas. Para Google Play o distribución de producción será necesario generar una firma release propia. Las funciones que requieren hardware real —Bluetooth, USB, Wi-Fi y lectura del vehículo— necesitan probarse con un adaptador ELM327 conectado; el modo Demo sí puede probarse sin vehículo.
