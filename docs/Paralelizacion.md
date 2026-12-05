# Informe de paralelización — Proyecto final

**Integrantes:** Luis Angel Victoria Garcia (2459529)

## 1. Cómo se paralelizó

### 1.1 Abstracción y Reparto

Todo el reparto usa `parallel` de `common`. No se usa ninguna otra.

| Función | Tipo de paralelismo | Cómo se parte | Cómo se combinan los resultados |
|---|---|---|---|
| `huellasPar` | De datos | El corpus en dos mitades | Concatenación `++` |
| `similitudesPar` | De tareas, dividir y vencer | El vector de parejas en dos mitades, recursivamente | Concatenación `++` |
| `indiceInvertidoPar` | De datos | Las huellas en dos mitades | `fusionar`: unión de conjuntos, con las posiciones de la mitad derecha desplazadas |
| `detectarDirectoPar` | Compuesta | `huellasPar` y `similitudesPar` | El ranking se arma en secuencial |
| `detectarConIndicePar` | Compuesta | `huellasPar`, `indiceInvertidoPar` y `similitudesPar` | `parejasCandidatas` y el ranking son secuenciales |

### 1.2 Criterio para dejar de partir

`similitudesPar` recibe un valor `corte`. Si el tramo de parejas tiene `corte`
elementos o menos, se resuelve en secuencial con `similitudes`. Si tiene más,
se parte en dos mitades con `splitAt` y se calculan a la vez. Si
$P$ es el numero de parejas, el número de tareas finales es la menor potencia
de dos que es mayor o igual que $P / \text{corte}$.

`huellasPar` e `indiceInvertidoPar` parten una sola vez, en dos mitades y no
tienen valor de corte.

### 1.3 La operación que combina

- **Concatenar vectores** es asociativa y tiene el vector vacio como elemento
  neutro. Como las mitades se concatenan en el mismo orden en que se partio,
  el resultado es el mismo que el secuencial.
- **Fusionar Indices** une los conjuntos de documentos de cada pedazo. La
  union de conjuntos es asociativa y conmutativa. Antes de fusionar hay que
  sumar el tamaño de la mitad izquierda a todas las posiciones de la mitad
  derecha porque esa mitad se indexó con un vector que empieza en cero.

```mermaid
flowchart TD
  C["corpus"] --> H["huellasPar: 2 mitades en paralelo"]
  H --> D1["directo: todas las parejas n(n-1)/2"]
  H --> I["con indice: indiceInvertidoPar, 2 mitades y fusion"]
  I --> K["parejasCandidatas, secuencial"]
  D1 --> S["similitudesPar: dividir y vencer con corte"]
  K --> S
  S --> R["ranking, secuencial"]
```

## 2. Condiciones de la medición

- **Maquina:** `Runtime.getRuntime.availableProcessors` reporta **12 núcleos**.
- **Herramienta:** ScalaMeter, con calentamiento de la máquina virtual entre 3
  y 10 corridas y 5 corridas medidas por cada resultado.
- **Entradas:** corpus al azar con `corpusAlAzar`, con $t = 500$ palabras por
  documento, vocabulario $v = 40$ y fragmentos de $k = 4$.
  El umbral es 0,05 y el ranking guarda los 20 primeros.
- **Un corpus distinto por experimento:** cada experimento crea su propio
  corpus al azar. Dentro de cada una de las tablas la versión secuencial y la paralela se
  miden sobre el mismo corpus. Entre las tablas no se puede comparar directamente.
- **Aceleración** es $t_{sec} / t_{par}$. **Ganancia (%)** es
  $(1 - t_{par}/t_{sec}) \cdot 100$.

## 3. Eleccion de $v$ y $k$

Con $n = 100$ documentos y $t = 500$ palabras:

| $v$ | $k$ | Candidatas | Totales | Sobreviven (%) |
|---|---|---|---|---|
| 20 | 3 | 4950 | 4950 | 100,0 |
| 20 | 4 | 3752 | 4950 | 75,8 |
| 20 | 5 | 352 | 4950 | 7,1 |
| 40 | 3 | 4848 | 4950 | 97,9 |
| 40 | 4 | 449 | 4950 | 9,1 |
| 40 | 5 | 12 | 4950 | 0,2 |
| 80 | 3 | 1906 | 4950 | 38,5 |
| 80 | 4 | 38 | 4950 | 0,8 |
| 80 | 5 | 1 | 4950 | 0,0 |
| 160 | 3 | 320 | 4950 | 6,5 |
| 160 | 4 | 1 | 4950 | 0,0 |
| 160 | 5 | 0 | 4950 | 0,0 |

Se trabajó con $v = 40$ y $k = 4$, donde sobrevive el 9,1 %, dentro del rango
útil del 5 % al 80 %. Con $v = 80$ y $k \geq 4$ casi no queda mucho que comparar y
con $v = 20$ y $k = 3$ todas las parejas sobreviven.

## 4. Resultados

### 4.1 Tabla 1: ($t = 500$, $v = 40$, $k = 4$, corte = 128)

| Docs n | Secuencial (ms) | Paralela (ms) | Aceleracion (x) | Ganancia (%) |
|---|---|---|---|---|
| 50 | 37,15 | 8,17 | 4,55 | 78,0 |
| 100 | 124,83 | 22,21 | 5,62 | 82,2 |
| 200 | 461,75 | 70,09 | 6,59 | 84,8 |
| 400 | 2010,75 | 270,90 | 7,42 | 86,5 |

### 4.2 Tabla 2: ($t = 500$, $v = 40$, $k = 4$)

| Docs n | Parejas totales | Candidatas | Directo (ms) | Con Indice (ms) | Aceleración (x) |
|---|---|---|---|---|---|
| 50 | 1225 | 113 | 40,53 | 28,89 | 1,40 |
| 100 | 4950 | 433 | 139,31 | 70,51 | 1,98 |
| 200 | 19900 | 1854 | 529,77 | 161,64 | 3,28 |
| 400 | 79800 | 7230 | 2238,63 | 405,01 | 5,53 |

Las candidatas son siempre mas o menos el 9 % de las parejas.

### 4.3 Tabla 3: ($t = 500$, $v = 40$, $k = 4$, corte = 128)

| Docs n | Secuencial (ms) | Paralela (ms) | Aceleracion (x) | Ganancia (%) |
|---|---|---|---|---|
| 50 | 28,84 | 35,39 | 0,81 | -22,7 |
| 100 | 78,62 | 64,59 | 1,22 | 17,8 |
| 200 | 153,25 | 131,31 | 1,17 | 14,3 |
| 400 | 410,67 | 287,95 | 1,43 | 29,9 |

### 4.4 Efecto del largo $t$

| Palabras t | Secuencial (ms) | Paralela (ms) | Aceleración (x) | Ganancia (%) |
|---|---|---|---|---|
| 300 | 233,10 | 36,53 | 6,38 | 84,3 |
| 500 | 430,48 | 70,23 | 6,13 | 83,7 |
| 1000 | 1167,29 | 173,63 | 6,72 | 85,1 |

### 4.5 Curva del corte

Hay 19900 parejas totales y 1854 candidatas.

| Corte | Tareas aprox. (19900 parejas) | Directo par (ms) | Aceleracion directo (x) | Con Indice par (ms) | Aceleración índice (x) |
|---|---|---|---|---|---|
| 8 | 4096 | 82,70 | 6,51 | 138,76 | 1,25 |
| 32 | 1024 | 76,58 | 7,03 | 137,39 | 1,26 |
| 128 | 256 | 78,97 | 6,81 | 139,50 | 1,24 |
| 512 | 64 | 92,78 | 5,80 | 157,27 | 1,10 |
| 2048 | 16 | 100,75 | 5,34 | 193,26 | 0,90 |
| 8192 | 4 | 185,67 | 2,90 | 188,20 | 0,92 |
| 32768 | 1 (no reparte) | 547,37 | 0,98 | 179,22 | 0,97 |

La última fila es la **fila de control** del directo, con un corte mayor que el
número de parejas no se reparte nada y la aceleración da 0,98, es decir 1.

### 4.6 Tiempo de cada etapa de la solucion con índice
Sobreviven 7086 de 79800 parejas.

| Etapa | Secuencial (ms) | Paralela (ms) | Aceleración de la etapa (x) | % del total secuencial |
|---|---|---|---|---|
| huellas | 39,50 | 28,97 | 1,36 | 12,1 |
| indiceInvertido | 96,96 | 167,59 | 0,58 | 29,8 |
| parejasCandidatas | 31,90 | no se reparte | 1,00 | 9,8 |
| similitudes (candidatas) | 156,56 | 30,69 | 5,10 | 48,2 |
| ranking | 0,23 | no se reparte | 1,00 | 0,1 |
| **Total** | **325,15** | **259,38** | **1,25** | 100,0 |

### 4.7 Las cuatro combinaciones

| Solución | Tiempo (ms) | Aceleración respecto al directo secuencial (x) |
|---|---|---|
| Directo secuencial | 538,01 | 1,00 |
| Con índice, secuencial | 173,39 | 3,10 |
| Directo paralelo | 78,97 | 6,81 |
| Con índice paralelo | 139,50 | 3,86 |

## 5. Análisis

### 5.1 En que parte gana el paralelismo y donde no gana

En la solución, el paralelismo gana en todos los tamaños medidos, desde
$n = 50$, hasta $n = 400$, y la ganancia crece con $n$. El trabajo 
crece con el cuadrado de $n$ y el costo de crear las tareas no cambia mucho.
El largo $t$ casi no cambia la aceleración (de 6,13 a 6,72 con $t$ de
300 a 1000) porque cada comparación crece con $t$ pero el reparto
sigue siendo igual de grande.

En la solución con indice el resultado cambia, con $n = 50$ el paralelo es
**más lento** que el secuencial (aceleración 0,81). Despues del indice quedan 113
parejas y el trabajo es de 29 ms aproximadamente, esto no alcanza para cubrir el costo de
la creación y coordinacion de las tareas. Con $n \geq 100$ el paralelo gana poco,
solo entre 1,17 y 1,43.

### 5.2 El valor de corte

El mejor valor medido fue **32** (7,03 en el directo y 1,26 en el indice) pero
8, 32 y 128 dan resultados parecidos (6,51 a 7,03 y 1,24 a 1,26), entonces
se puede elegir uno de esa meseta, por ejemplo 128 o 32. Por encima de 512 la
aceleracion baja porque hay menos tareas que nucleos, con corte 8192 quedan 4
tareas y la aceleracion es 2,90 y con 32768 queda una sola tarea y es 0,98. Por
debajo de 8 habria más tareas con muy poco trabajo. Incluso con 4096 tareas (corte 8) 
el costo de crearlas no se nota mucho, porque comparar una pareja de huellas de 
500 fragmentos es una operación muy costosa.

### 5.3 Efecto de $v$ y $k$ en las parejas candidatas

La probabilidad de que dos documentos al azar compartan un fragmento es del
orden de $t^2 / v^k$. Con $t = 500$ y $v = 40$, $k = 4$ da cerca de 0,1, y se
midió 0,091. Subir $k$ o $v$ la hace caer rapido, con $k = 4$, pasar de
$v = 40$ a $v = 80$ lleva la fracción de 9,1 % a 0,8 %. Con $v$ pequeño y $k$
pequeño casi todas las parejas sobreviven (100 % con $v = 20$ y $k = 3$) y el
índice no sirve para nada.

### 5.4 ¿Rinde más el indice o el paralelismo?

Con $n = 200$, el índice solo da 3,10 veces y el paralelismo solo
da 6,81. Con 12 núcleos, el paralelismo rinde más que el índice en este
tamaño. El índice mejora con $n$ (de 1,40 con $n = 50$ a 5,53 con $n = 400$),
porque evita comparaciones y su ventaja crece con el cuadrado de $n$.

### 5.5 ¿Se acumulan las dos ganancias?

No, porque si se acumularan, aplicar los dos cambios daría cerca de $3{,}10 \times 6{,}81$,
unas 21 veces. Se midieron 3,86. Es **peor que el paralelismo solo**.

La tabla 4.6 muestra hacia donde se fue el trabajo. Cuando el indice descarta el 91 %
de las parejas:

- `similitudes`, que es lo que si se reparte bien (5,10 veces), pasa a ser solo
  el 48,2 % del tiempo.
- `indiceInvertido` es el 29,8 % y su versión paralela es **más lenta** que la
  secuencial (167,59 y 96,96 ms). Pienso que esto se debe a que solo se parte en dos
  mitades, a que hay que recorrer todas las entradas de la mitad derecha para
  mover sus posiciones y a que `fusionar` recorre ese índice entero en
  secuencial, ese trabajo cuesta más de lo que se ahorra.
- `parejasCandidatas` es el 9,8 % y no se reparte.
- `huellas` es el 12,1 % y solo se parte en dos, entonces no puede pasar de 2 veces.

En el directo, casi todo el tiempo está en `similitudes` sobre todas
las parejas, que es justo lo que mejor se reparte.

### 5.6 La ley de Amdahl

Si $f$ es la fracción del calculo que no se reparte y $p$ el número de núcleos,
la aceleración máxima es

$$S(p) = \frac{1}{f + \frac{1 - f}{p}}$$

y conocida la aceleracion medida $S$, se puede estimar $f$ con

$$f = \frac{1/S - 1/p}{1 - 1/p}$$

Con $p = 12$:

| Solucion | $n$ | $S$ medida | $f$ estimada | Techo con infinitos núcleos ($1/f$) |
|---|---|---|---|---|
| Directo | 400 | 7,42 | 5,6 % | 17,8 |
| Con índice | 400 | 1,43 | 67,2 % | 1,5 |

En la solucion con índice el 67 % del tiempo queda en partes que no se
reparten bien.

Con los tiempos por etapa se calcula el techo de esta implementación sin
la aceleración medida. Solo `parejasCandidatas` y `ranking` no tienen
versión paralela, son el 9,9 % del tiempo (32,13 de 325,15 ms), y eso daría un
techo de 10 veces mas o menos si todo lo demas fuera ideal. Pero `huellas` y
`indiceInvertido` se parten solo en dos mitades, entonces no pueden pasar de 2
veces y `similitudes` puede llegar a 12. Con esos límites el tiempo mínimo es

$$\frac{39{,}50}{2} + \frac{96{,}96}{2} + 31{,}90 + \frac{156{,}56}{12} + 0{,}23 \approx 113{,}4 \text{ ms}$$

y el techo es $325{,}15 / 113{,}4 \approx 2{,}87$ veces. Lo que se midió fue 1,25 con las
etapas y 1,43 en la tabla 3. La diferencia con el techo se explica
porque `indiceInvertidoPar` es mas lenta que la secuencial.

## 6. Limitaciones

- Los resultados son de una sola maquina de 12 núcleos y de corpus de hasta 400
  documentos.
- Cada experimento usa un corpus aleatorio diferente y 5 corridas, entonces
  diferencias pequeñas quedan dentro del ruido.
- Las explicaciones de por qué `indiceInvertidoPar` es lenta son solamente hipotesis.
  No se midió por separado el costo del desplazamiento ni tampoco el de `fusionar`.