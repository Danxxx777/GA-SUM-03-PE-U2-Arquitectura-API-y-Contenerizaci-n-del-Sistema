# Bloque 1 · API, JWT y Postman

Esta carpeta reúne la [carátula](bloque-1-caratula.tex), la [implementación](bloque-1-api.tex), los [aportes](bloque-1-aportes.tex) y las [referencias](bloque-1-fuentes.bib). El contrato OpenAPI, la colección Postman y las instrucciones para la demostración están en [docs/api](../../api/README.md). La guía para el equipo está en [Integración](../../api/INTEGRACION.md).

## Compilar el bloque

Usar pdfLaTeX, Biber y los paquetes `babel` (español), `hyperref`, `biblatex` y `biblatex-ieee`. Desde esta carpeta:

```text
pdflatex bloque-1.tex
biber bloque-1
pdflatex bloque-1.tex
pdflatex bloque-1.tex
```

## Incorporar al informe del equipo

Con `docs/` como directorio de compilación, añadir `\addbibresource{informe/bloque-1/bloque-1-fuentes.bib}` al preámbulo y usar `\input{informe/bloque-1/bloque-1-caratula}`, `\input{informe/bloque-1/bloque-1-api}` y `\input{informe/bloque-1/bloque-1-aportes}` en las ubicaciones correspondientes. Conservar una sola carátula y una sola sección de aportes en el informe consolidado.
