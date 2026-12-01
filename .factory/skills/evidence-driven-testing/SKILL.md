---
name: evidence-driven-testing
description: Prueba el cambio con evidencia: reproducir antes, verificar después. Usar antes de abrir la PR.
---
1. **Antes:** escribe el test (o comando `curl`) que demuestra el problema o la ausencia de la feature. Ejecútalo, guarda la salida en `../..`.
2. Implementa.
3. **Después:** mismo test en verde + `../..`. Salida en `evidence/after.txt`.
4. Si hay app ejecutable: arráncala y prueba el flujo real (`mvn spring-boot:run` + `curl`).
