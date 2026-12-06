# Informe de procesos

## 1. Desarrollo de la solución

Todos los textos se convierten en fragmentos de $k$ palabras y dos documentos se comparan con el índice de Jaccard de sus huellas.
La solución directa compara todas las parejas. La solución con índice compara solo las que comparten algún fragmento.

```mermaid
flowchart LR
  T["texto"] -->|normalizar| P["palabras"]
  P -->|fragmentos| F["fragmentos de k palabras"]
  F -->|toSet| H["huella"]
  H -->|indiceInvertido| I["indice"]
  I -->|parejasCandidatas| C["parejas candidatas"]
  H -->|"jaccard por pareja"| S["similitudes"]
  C --> S
  S -->|ranking| R["ranking final"]
```

## 2. Enfoque de funciones

En la solucion ni los ciclos ni las variables cambian. Cada paso es una funcion
que recibe otra función como argumento (`map`, `filter`, `foldLeft`, `sortBy`,
`flatMap`) o una expresión `for` con `yield`, que el compilador traduce como
`map`, `flatMap` y `withFilter`.

| Funcion | Herramienta de alto orden | Funcion que recibe |
|---|---|---|
| `normalizar` | `map`, `filter` | `c => if (c.isLetterOrDigit) c else ' '` y `w => w.nonEmpty` |
| `huella` | `toSet` sobre el resultado de `fragmentos` | no recibe |
| `huellas` | `map` | `d => huella(d, k)` |
| `parejas` | `for` con dos generadores: `flatMap` y `map` | `i => ...` y `j => (i, j)` |
| `similitudes` | `map` | `(i, j) => (i, j, jaccard(hs(i), hs(j)))` |
| `indiceInvertido` | `foldLeft` dentro de `foldLeft` | la que agrega un documento al conjunto de cada fragmento |
| `parejasCandidatas` | `for` con tres generadores y una condición: `flatMap`, `withFilter` y `map`; luego `distinct` y `sorted` | `j => (i, j)` |
| `ranking` | `filter`, `sortBy`, `take` | `m => m._3 >= umbral` y `m => (-m._3, m._1, m._2)` |
| `fusionar` | `foldLeft` | la que une los conjuntos de cada fragmento |
| `indiceInvertidoPar` | `map` sobre el mapa de la mitad derecha | `docs => docs.map(i => i + mitad)` |
| `huellasPar`, `similitudesPar`, `indiceInvertidoPar` | `parallel` | recibe los dos cómputos que se ejecutan a la vez |

## 3. Funciones recursivas

### 3.1 `fragmentos`: recursion de cola

```scala
def fragmentos(ts: Vector[String], k: Int): Vector[Fragmento] = {
  @scala.annotation.tailrec
  def aux(resto: Vector[String], acc: Vector[Fragmento]): Vector[Fragmento] =
    if (resto.length < k) acc
    else aux(resto.tail, acc :+ resto.take(k))

  if (k < 1) Vector()
  else aux(ts, Vector())
}
```

- **Caso base:** si quedan menos de $k$ palabras, no cabe otro fragmento y se
  devuelve el acumulador.
- **Caso recursivo:** se toma el fragmento formado por las primeras $k$
  palabras del tramo, se agrega al acumulador y se sigue con el tramo sin su
  primera palabra.
- **Por qué es de cola:** la llamada a `aux` es lo último que hace la función y
  no queda ninguna operación pendiente, porque lo que ya está calculado viaja en `acc`.
  La anotacion `@tailrec` hace que el compilador lo compruebe.
- **Guarda:** si $k < 1$ se devuelve el vector vacio, para que la recursión no
  se quede sin terminar.

**Ejemplo:** `fragmentos(Vector("a", "b", "c", "d"), 3)`.

| Paso | Llamado | `resto` | `acc` | Decisión |
|---|---|---|---|---|
| 1 | `aux(a b c d, vacío)` | 4 palabras | ninguno | 4 no es menor que 3: agrega `(a, b, c)` |
| 2 | `aux(b c d, ...)` | 3 palabras | `(a,b,c)` | 3 no es menor que 3: agrega `(b, c, d)` |
| 3 | `aux(c d, ...)` | 2 palabras | `(a,b,c)`, `(b,c,d)` | 2 es menor que 3: **devuelve `acc`** |

Resultado: `Vector((a,b,c), (b,c,d))`, que son $t - k + 1 = 4 - 3 + 1 = 2$
fragmentos.

**Estado de la pila en cada paso.** Por el `@tailrec`, el compilador
convierte la recursión en un ciclo y **reutiliza un solo marco** para `aux`:

| Paso | Pila de llamados | Marcos de `aux` |
|---|---|---|
| Antes de empezar | `fragmentos` | 0 |
| 1 | `fragmentos` → `aux(a b c d, vacío)` | 1 |
| 2 | `fragmentos` → `aux(b c d, 1 fragmento)` (El mismo marco con parámetros nuevos) | 1 |
| 3 | `fragmentos` → `aux(c d, 2 fragmentos)` (El mismo marco) | 1 |
| Fin | `fragmentos` devuelve el acumulador | 0 |

```mermaid
sequenceDiagram
    participant F as fragmentos(a b c d, 3)
    participant A1 as aux(a b c d, vacio)
    participant A2 as aux(b c d, 1 fragmento)
    participant A3 as aux(c d, 2 fragmentos)

    F->>A1: llamada inicial
    A1->>A2: tail call, agrega (a b c)
    A2->>A3: tail call, agrega (b c d)
    A3-->>F: devuelve el acumulador
```

Si la recursión **no fuera de cola** por ejemplo con `resto.take(k) +: aux(resto.tail)`,
cada llamado se queda esperando al siguiente para poner antes su fragmento, la
pila crece a 3 marcos en este ejemplo y a mil mas o menos con un documento de
1000 palabras.

**Con el ejemplo 1 del enunciado**, `fragmentos` de
`"el gato duerme en el sofa"` con $k = 3$:

| Paso | `resto` | Fragmentos acumulados | Decision |
|---|---|---|---|
| 1 | el gato duerme en el sofa | 0 | agrega `(el, gato, duerme)` |
| 2 | gato duerme en el sofa | 1 | agrega `(gato, duerme, en)` |
| 3 | duerme en el sofa | 2 | agrega `(duerme, en, el)` |
| 4 | en el sofa | 3 | agrega `(en, el, sofa)` |
| 5 | el sofa | 4 | solo hay 2 palabras: **devuelve los 4 fragmentos** |

Casos Limites: con `Vector("a", "b")` y $k = 3$ el primer llamado ya cumple el
caso base y devuelve el vector vacio. Con $k = 0$ la guarda devuelve el vector
vacío sin entrar a `aux`.

### 3.2 `similitudesPar`: dividir y vencer

```scala
def similitudesPar(hs: Vector[Huella], ps: Vector[Pareja],
                   corte: Int): Vector[Medicion] = {
  val limite = math.max(corte, 1)

  def aux(tramo: Vector[Pareja]): Vector[Medicion] =
    if (tramo.length <= limite) similitudes(hs, tramo)
    else {
      val (izquierda, derecha) = tramo.splitAt(tramo.length / 2)
      val (resIzquierda, resDerecha) = parallel(aux(izquierda), aux(derecha))
      resIzquierda ++ resDerecha
    }

  aux(ps)
}
```

- **Caso base:** si el tramo tiene `limite` parejas o menos, se calcula en
  secuencial con `similitudes`.
- **Caso recursivo:** se parte el tramo a la mitad con `splitAt`, se
  resuelven a la vez con `parallel` y se **concatenan en el mismo orden**.
- **No es de cola:** despues de los dos llamados queda pendiente la
  concatenación `++`. No es problema porque la pila solo llega a la
  profundidad de la división que es logarítmica.
- **Guarda:** `limite = math.max(corte, 1)` evita que un tramo de una sola pareja
  se parta infinitamente si `corte` es cero o un numero negativo.

**Ejemplo:** cinco parejas `P1, ..., P5` y `corte = 2`.

| Paso | Llamado en ejecución | Pila de llamados | Que pasa |
|---|---|---|---|
| 1 | `aux(P1..P5)` | `aux(5)` | 5 es mayor que 2: `splitAt(2)` da `[P1, P2]` y `[P3, P4, P5]`, y `parallel` lanza las dos |
| 2 | `aux(P1, P2)` | `aux(5)` → `aux(2)` | 2 no supera 2: **hoja**, calcula `[m1, m2]` y retorna |
| 3 | `aux(P3, P4, P5)` | `aux(5)` → `aux(3)` | 3 es mayor que 2: `splitAt(1)` da `[P3]` y `[P4, P5]` |
| 4 | `aux(P3)` | `aux(5)` → `aux(3)` → `aux(1)` | **hoja**, calcula `[m3]` y retorna |
| 5 | `aux(P4, P5)` | `aux(5)` → `aux(3)` → `aux(2)` | **hoja**, calcula `[m4, m5]` y retorna |
| 6 | retorna `aux(3)` | `aux(5)` → `aux(3)` | `[m3] ++ [m4, m5]` es `[m3, m4, m5]` |
| 7 | retorna `aux(5)` | `aux(5)` | `[m1, m2] ++ [m3, m4, m5]` es `[m1, m2, m3, m4, m5]` |

La tabla sigue las llamadas de una en una. Con `parallel`, los
pasos 2 y 3 suceden al mismo tiempo, una mitad corre en otra tarea mientras la otra
sigue en el hilo actual y `parallel` espera a las dos antes de seguir. La
profundidad máxima de la pila es de 3 marcos.

```mermaid
flowchart TD
  R["aux(P1..P5): 5 parejas, mayor que el corte"] -->|parallel| L["aux(P1, P2): hoja"]
  R -->|parallel| D["aux(P3..P5): 3 parejas, mayor que el corte"]
  D -->|parallel| D1["aux(P3): hoja"]
  D -->|parallel| D2["aux(P4, P5): hoja"]
```

Las hojas de izquierda a derecha, son `[P1, P2]`, `[P3]` y `[P4, P5]`, cubren las
cinco parejas, una vez cada una y en orden.

**Profundidad con las entradas de las mediciones.** Con $n = 400$ hay $P = 79800$
parejas y `corte = 128`. Cada nivel parte el tramo a la mitad, los tamaños son
79800, 39900, 19950, 9975, 4988, 2494, 1247, 624, 312, 156 y 78. El último ya no
supera 128, entonces la pila llega a **11 marcos**, mas o menos
$\lceil \log_2(P / \text{corte}) \rceil + 1$.

## 4. Trazas de las funciones de alto orden

### `normalizar`

`normalizar("El gato, duerme!")`:

| Paso | Operación | Resultado |
|---|---|---|
| 1 | `toLowerCase` | `"el gato, duerme!"` |
| 2 | `map` cambia lo que no es letra ni dígito por un espacio | `"el gato  duerme "` |
| 3 | `split(" ")` | `"el"`, `"gato"`, `""`, `"duerme"` |
| 4 | `filter` quita las cadenas vacías | `"el"`, `"gato"`, `"duerme"` |
| 5 | `toVector` | `Vector("el", "gato", "duerme")` |

### `huella` y `huellas`

`huella` es `fragmentos(...).toSet`. El conjunto elimina los pedazos
repetidos. Con las palabras `a b a b a` y $k = 2$:

| Fragmentos 4 por posición | `(a,b)`, `(b,a)`, `(a,b)`, `(b,a)` |
|---|---|
| Huella | `{(a,b), (b,a)}`, con 2 elementos |

Por eso $\lvert H_k(d) \rvert \leq t - k + 1$: aquí $2 < 4$. `huellas` aplica
`huella` a cada documento con `map` y conserva el orden del corpus.

### `jaccard`

Con las huellas del ejemplo 1: $H_3(d_0)$ y $H_3(d_1)$ tienen 4 fragmentos cada
una y comparten 2.

| Paso | Cálculo | Resultado |
|---|---|---|
| 1 | `intersect` | 2 fragmentos |
| 2 | unión $= 4 + 4 - 2$ | 6 |
| 3 | $2 / 6$ | $0{,}333$ |

Hay 2 huellas vacias, la unión es 0 y la función devuelve `0.0` sin dividir nada.

### `parejas`

`parejas(3)` se escribe con un `for` de dos generadores. El compilador lo
traduce a `Vector.range(0, 3).flatMap(i => Vector.range(i + 1, 3).map(j => (i, j)))`:

| `i` | `j` que se generan | Parejas |
|---|---|---|
| 0 | 1, 2 | `(0,1)`, `(0,2)` |
| 1 | 2 | `(1,2)` |
| 2 | ninguno, porque `range(3, 3)` es vacío | |

Resultado: `(0,1)`, `(0,2)`, `(1,2)`, o sea $3 \cdot 2 / 2 = 3$ parejas.

### `similitudes`

`ps.map { case (i, j) => (i, j, jaccard(hs(i), hs(j))) }` aplica `jaccard` a la
pareja de huellas de cada pareja. Con el ejemplo 1 y las tres parejas anteriores:
`(0,1,0.333)`, `(0,2,0.0)` y `(1,2,0.0)`.

### `indiceInvertido`

Un `foldLeft` externo recorre las huellas con su posición y uno interno recorre
los fragmentos de cada huella, esto agrega la posición al conjunto del fragmento.
Con dos huellas pequeñas, `H0 = {A, B}` y `H1 = {B, C}`:

| Paso | Huella y fragmento | Mapa despues del paso |
|---|---|---|
| Inicio | | vacio |
| 1 | `H0`, fragmento `A` | `A → {0}` |
| 2 | `H0`, fragmento `B` | `A → {0}`, `B → {0}` |
| 3 | `H1`, fragmento `B` | `A → {0}`, `B → {0, 1}` |
| 4 | `H1`, fragmento `C` | `A → {0}`, `B → {0, 1}`, `C → {1}` |

### `parejasCandidatas`

El `for` toma el conjunto de cada entrada y conforma las parejas $i < j$. Se
traduce a
`idx.values.toVector.flatMap(docs => docs.toVector.flatMap(i => docs.toVector.withFilter(j => i < j).map(j => (i, j))))`.
Con un indice `X → {0, 1}` y `Y → {0, 1, 2}`:

| Entrada | Parejas que genera |
|---|---|
| `X → {0, 1}` | `(0,1)` |
| `Y → {0, 1, 2}` | `(0,1)`, `(0,2)`, `(1,2)` |
| Juntas | `(0,1)`, `(0,1)`, `(0,2)`, `(1,2)` |
| `distinct` y `sorted` | `(0,1)`, `(0,2)`, `(1,2)` |

Un conjunto que tiene un solo documento no genera ninguna pareja. El orden con que
`idx.values` entrega las entradas no está definido y por eso se ordena al final.

### `ranking`

Con `ss = [(0,1,0.3), (0,2,0.8), (1,2,0.8), (1,3,0.1)]`, umbral 0,3 y `p = 2`:

| Paso | Operacion | Resultado |
|---|---|---|
| 1 | `filter` con similitud $\geq 0{,}3$ | `(0,1,0.3)`, `(0,2,0.8)`, `(1,2,0.8)` |
| 2 | `sortBy` con `(-sim, i, j)` | `(0,2,0.8)`, `(1,2,0.8)`, `(0,1,0.3)` |
| 3 | `take(2)` | `(0,2,0.8)`, `(1,2,0.8)` |

El signo de resta pone la similitud mas alta primero. Si dos parejas quedan empatadas,
decide `(i, j)`, de forma que el resultado no depende del orden en que llegaron.

## 5. Funciones paralelas de un solo nivel

### `huellasPar`

Parte el corpus a la mitad con `take` y `drop`, calcula las huellas de cada
una a la vez con `parallel` y concatena en el mismo orden. Con cuatro
documentos:

| Tarea | Documentos | Resultado |
|---|---|---|
| Izquierda | `D0`, `D1` | `H0`, `H1` |
| Derecha | `D2`, `D3` | `H2`, `H3` |
| Concatenación | | `H0`, `H1`, `H2`, `H3` |

### `fusionar` e `indiceInvertidoPar`

`fusionar` parte del primer indice y le agrega entrada por entrada el segundo.
Si un fragmento está en los dos, une los conjuntos con `++`.

`indiceInvertidoPar` indexa cada mitad por separado, pero **la mitad derecha
empieza a contar desde el principio**. Antes de fusionar hay que sumarle el tamaño 
de la mitad izquierda. Con cuatro huellas:
`H0 = {A}`, `H1 = {A, B}`, `H2 = {B}`, `H3 = {A}` y `mitad = 2`:

| Paso | Que se calcula | Resultado |
|---|---|---|
| 1 | Indice de la mitad izquierda `[H0, H1]` | `A → {0, 1}`, `B → {1}` |
| 2 | Índice de la mitad derecha `[H2, H3]`, con posiciones locales | `B → {0}`, `A → {1}` |
| 3 | Desplazar la derecha sumando `mitad = 2` | `B → {2}`, `A → {3}` |
| 4 | `fusionar` con la union de conjuntos | `A → {0, 1, 3}`, `B → {1, 2}` |

El resultado es igual al del índice secuencial: `A` aparece en las huellas
0, 1 y 3, y `B` en 1 y 2. **Sin el paso 3**, `A` quedaría con `{0, 1}` y `B` con
`{0, 1}` y el indice apunta a documentos equivocados sin que nada lo advierta.

## 6. Soluciones completas

Con el ejemplo 1 del enunciado ($k = 3$, $\tau = 0{,}2$, $p = 5$):

| Etapa | `detectarDirecto` | `detectarConIndice` |
|---|---|---|
| `huellas` | `H0`, `H1`, `H2` | `H0`, `H1`, `H2` |
| Parejas para comparar | las 3: `(0,1)`, `(0,2)`, `(1,2)` | solo las candidatas |
| Indice | no se construye | los dos fragmentos `(el,gato,duerme)` y `(gato,duerme,en)` mandan a `{0, 1}`, y los demás a un solo documento |
| Candidatas | | `(0,1)` |
| `similitudes` | `(0,1,0.333)`, `(0,2,0)`, `(1,2,0)` | `(0,1,0.333)` |
| `ranking` | `(0,1,0.333)` | `(0,1,0.333)` |

Las dos dan el mismo ranking, la version con índice hizo una comparación en vez
de tres. `detectarDirectoPar` y `detectarConIndicePar` siguen los mismos pasos,
pero con `huellasPar`, `similitudesPar` e `indiceInvertidoPar`.

## 7. Lo que se analiza del proceso

- **Se escribió primero la versión secuencial completa**, con sus pruebas y
  después la paralela. De ese modo cada función paralela se puede comparar con una
  referencia que ya funciona.
- **`fragmentos` es la única recursión explicita de cola.** El resto del
  recorrido se resuelve con funciones de alto orden, porque cada paso es una
  transformación de una colección completa. Asi evita las variables que cambian.
- **El orden de los resultados se fija con claves de ordenamiento.** `ranking`
  desempata por `(i, j)` y `parejasCandidatas` ordena sus parejas, porque el
  orden con que un `Map` entrega sus entradas no esta definido. Gracias a eso
  `detectarDirecto` y `detectarConIndice` pueden dar exactamente el mismo
  ranking.
- **Las funciones recursivas llevan una guarda**, para que no queden sin terminar con
  entradas fuera de rango.
- **El desplazamiento de `indiceInvertidoPar`**, que
  produce un resultado equivocado sin que haya errores de compilacion.