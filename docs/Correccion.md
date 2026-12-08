# Informe de corrección

- En las funciones **recursivas** demuestro $\forall a : P_f(a) = f(a)$ por
  inducción estructural.
- En la recursión **de cola** (`fragmentos`) defino el estado, el estado inicial,
  el estado final, la transformacion y un invariante y demuestro que el
  invariante se conserva y que el proceso termina.
- En las funciones de **alto orden** sobre colecciones (`map`, `filter`,
  `foldLeft`, `for` con `yield`) uso la definición de cada operacion y una
  inducción sobre la coleccion.

## 1. Notación

- Un documento tiene $t$ palabras $ts = \langle w_0, \dots, w_{t-1} \rangle$ y
  $k \geq 1$ es el tamaño del fragmento.
- $\mathrm{drop}_i(ts) = \langle w_i, \dots, w_{t-1} \rangle$.
- El fragmento en la posición $i$ es
  $g_i = \langle w_i, \dots, w_{i+k-1} \rangle$, para $0 \leq i \leq t - k$.
- La huella es $H_k(d) = \{ g_i \mid 0 \leq i \leq t-k \}$.
- En un corpus de $n$ documentos, $H_i = H_k(d_i)$ y el indice invertido es
  $\mathcal{I}(g) = \{ i \mid g \in H_i \}$.
- $J(A, B) = \dfrac{\lvert A \cap B \rvert}{\lvert A \cup B \rvert}$ con $J(\varnothing, \varnothing) = 0$.
- $l_1 \mathbin{+\!+} l_2$ es la concatenación de listas y $\langle\,\rangle$ es la
  lista vacia.

## 2. Lemas

### Lema 1: `map` y la concatenacion

Para toda función $f$ y listas $xs$, $ys$:

$$\mathrm{map}(f,\ xs \mathbin{+\!+} ys) = \mathrm{map}(f, xs) \mathbin{+\!+} \mathrm{map}(f, ys)$$

- **Caso base**, $xs = \langle\,\rangle$: los dos lados son $\mathrm{map}(f, ys)$.
- **Paso**, $xs = x \cdot xs'$: por definición de `map` y por la hipótesis de
  inducción,

$$\mathrm{map}(f,\ x \cdot (xs' \mathbin{+\!+} ys)) = f(x) \cdot \big(\mathrm{map}(f, xs') \mathbin{+\!+} \mathrm{map}(f, ys)\big) = \mathrm{map}(f,\ x \cdot xs') \mathbin{+\!+} \mathrm{map}(f, ys) \qquad \blacksquare$$

### Lema 2: partir un tramo

Sea un tramo de longitud $\ell \geq 2$ y $a = \lfloor \ell / 2 \rfloor$. Entonces
`splitAt` lo parte en dos tramos $u$ y $v$ con

$$u \mathbin{+\!+} v = \text{tramo}, \qquad 1 \leq \lvert u \rvert = a < \ell, \qquad 1 \leq \lvert v \rvert = \ell - a < \ell$$

*Demostración.* Si $\ell \geq 2$ entonces $a \geq 1$. A demas $a \leq \ell/2 < \ell$.
Como $a \geq 1$, $\ell - a < \ell$, y como $a \leq \ell / 2$, $\ell - a \geq \ell/2 \geq 1$.
$\blacksquare$

Por eso **las dos partes no se solapan y juntas son todo el tramo**: no se
pierde ni se repite ningún elemento. Y como cada mitad es mas corta que el
tramo, la recursión termina.

### Lema 3: `parallel` no cambia los valores

`parallel(a, b)` devuelve la pareja de valores de $a$ y $b$. Las funciones del
proyecto solo leen estructuras inmutables y no modifican ningún
estado. Por eso el valor de cada calculo es el mismo asi se ejecute en
otro hilo antes o despues del otro y `parallel(a, b)` $= (a, b)$ como valores.

## 3. `normalizar`

**Especificacion.** Sea $x$ una cadena y $\lambda(x)$ la misma cadena en
minúsculas. Una *palabra* es una subcadena de $\lambda(x)$ formada solo
por letras y dígitos. Se pide $\mathrm{normalizar}(x) = \langle \text{palabras de } \lambda(x), \text{ en orden} \rangle$.

**Argumento paso a paso**

1. `toLowerCase` produce $\lambda(x)$.
2. `map(c => if (c.isLetterOrDigit) c else ' ')` produce una cadena $u$ de la
   misma longitud, las letras y digitos quedan en su posición y todo otro
   caracter pasa a ser un espacio. Entonces los caracteres de $u$ que **no** son
   espacio son exactamente las letras y dgitos de $\lambda(x)$.
3. `split(" ")` corta $u$ en cada espacio. Las piezas son las rachas maximales
   de caracteres que no son espacio, sumadas las piezas vacias que aparecen cuando
   hay espacios seguidos o al principio.
4. `filter(w => w.nonEmpty)` quita todas las piezas vacías y deja solo las
   rachas maximales en orden.

## 4. `fragmentos` (recursión de cola)

**Especificación.**

$$F_k(ts) = \begin{cases}
\langle g_0, g_1, \dots, g_{t-k} \rangle & \text{si } t \geq k \\
\langle\,\rangle & \text{si } t < k
\end{cases}$$

**Programa.** La auxiliar `aux(resto, acc)` devuelve `acc` si `resto` tiene menos
de $k$ palabras y si no entonces llama a `aux(resto.tail, acc :+ resto.take(k))`. La
funcion externa llama a `aux(ts, Vector())` y devuelve el vector vacío si
$k < 1$.

**El proceso iterativo.**

- **Estado:** $s = (r, acc)$, y llamo $i = t - \lvert r \rvert$ a cuantas
  palabras se han consumido.
- **Estado inicial:** $s_0 = (ts, \langle\,\rangle)$, con $i = 0$.
- **Estado final:** $s$ es final si $\lvert r \rvert < k$.
- **Transformación:**
  $\mathrm{transformar}(r, acc) = (r.\mathrm{tail},\ acc \mathbin{:+} r.\mathrm{take}(k))$.
- **Invariante:**

$$\mathrm{Inv}(r, acc) \equiv r = \mathrm{drop}_i(ts) \ \land\ acc = \langle g_0, \dots, g_{i-1} \rangle \ \land\ 0 \leq i \leq \max(t - k + 1,\ 0)$$

**1. $\mathrm{Inv}(s_0)$.** Con $i = 0$: $r = ts = \mathrm{drop}_0(ts)$, $acc$ es vacío y
$0 \leq \max(t-k+1, 0)$.

**2. La transformacion conserva el invariante.** Sea $s$ no final con
$\mathrm{Inv}(s)$. Como $\lvert r \rvert = t - i \geq k$, se tiene $i \leq t - k$.

- $r.\mathrm{tail} = \mathrm{drop}_{i+1}(ts)$.
- $r.\mathrm{take}(k) = \langle w_i, \dots, w_{i+k-1} \rangle = g_i$, que existe porque
  $i + k - 1 \leq t - 1$. Entonces el acumulador nuevo es $\langle g_0, \dots, g_i \rangle$.
- El nuevo $i + 1 \leq t - k + 1 \leq \max(t-k+1, 0)$.

**3. En el estado final el acumulador es la respuesta.**

- Si $t \geq k$: por el invariante $i \leq t - k + 1$ y por ser final
  $t - i < k$, o sea $i \geq t - k + 1$. Entonces $i = t - k + 1$ y
  $acc = \langle g_0, \dots, g_{t-k} \rangle = F_k(ts)$.
- Si $t < k$: el estado inicial ya es final, con $acc = \langle\,\rangle = F_k(ts)$.
- Si $k < 1$: la funcion externa devuelve $\langle\,\rangle$ sin entrar a `aux`.

**4. Termina.** En cada paso $\lvert r \rvert$ baja en 1 y el proceso se detiene
cuando $\lvert r \rvert < k$. Hace exactamente $\max(t - k + 1, 0)$ pasos.

Por tanto $\mathrm{fragmentos}(ts, k) = F_k(ts)$. $\blacksquare$

**Los llamados, con el ejemplo del enunciado** ($ts$ = `el gato duerme en el sofa`,
$t = 6$, $k = 3$):

| Paso | $i$ | $\lvert r \rvert$ | $acc$ | ¿Final? | Se agrega |
|---|---|---|---|---|---|
| 0 | 0 | 6 | vacío | no, $6 \geq 3$ | $g_0$ = (el, gato, duerme) |
| 1 | 1 | 5 | $g_0$ | no | $g_1$ = (gato, duerme, en) |
| 2 | 2 | 4 | $g_0, g_1$ | no | $g_2$ = (duerme, en, el) |
| 3 | 3 | 3 | $g_0, g_1, g_2$ | no, $3 \geq 3$ | $g_3$ = (en, el, sofa) |
| 4 | 4 | 2 | $g_0, \dots, g_3$ | **si, $2 < 3$** | devuelve $acc$ |

Hay $4 = t - k + 1$ fragmentos y el invariante $acc = \langle g_0, \dots, g_{i-1} \rangle$
se cumple en cada fila.

## 5. `huella`, `huellas` y la primera propiedad

`huella(d, k)` es `fragmentos(palabras(d), k).toSet`. Como `toSet` conserva
los elementos de la lista y descarta los repetidos,

$$\mathrm{huella}(d, k) = \{ g_i \mid 0 \leq i \leq t - k \} = H_k(d)$$

`huellas(c, k)` es `c.map(d => huella(d, k))`. Por la definicion de `map`, su
elemento en la posicion $i$ es $H_k(d_i)$ y tiene $n$ elementos, en el orden del
corpus. $\blacksquare$

### Propiedad 1: $\lvert H_k(d) \rvert \leq t - k + 1$, con igualdad si y solo si no hay fragmentos repetidos

(Si $t < k$ no hay fragmentos y la cota se lee $\max(t - k + 1, 0) = 0$.)

*Demostracion.* Si $t < k$, $H_k(d) = \varnothing$ y no hay fragmentos que repetir.
Si $t \geq k$, sea la función

$$\varphi : \{0, 1, \dots, t - k\} \to H_k(d), \qquad \varphi(i) = g_i$$

Es sobreyectiva. El dominio tiene $t - k + 1$
elementos y la imagen de un conjunto finito no puede tener mas elementos que
el, $\lvert H_k(d) \rvert \leq t - k + 1$. Hay igualdad si y solo si $\varphi$ es
inyectiva, o sea si $g_i \neq g_j$ para todo $i \neq j$, es decir, si ningún
fragmento aparece en dos posiciones. $\blacksquare$

**Comprobación.** Con las palabras `a b a b a` y $k = 2$ los fragmentos son
`(a,b)`, `(b,a)`, `(a,b)`, `(b,a)`: $t - k + 1 = 4$, pero la huella tiene 2
elementos porque hay repetidos.

## 6. `jaccard`

**Programa.** Calcula `inter` $= \lvert A \cap B \rvert$ y `union` $= \lvert A \rvert + \lvert B \rvert - \text{inter}$.
Devuelve `0.0` si `union` es 0 y `inter / union` en otro caso.

**Corrección.** Por inclusion y exclusión,
$\lvert A \cup B \rvert = \lvert A \rvert + \lvert B \rvert - \lvert A \cap B \rvert$,
entonces `union` $= \lvert A \cup B \rvert$.

- Si `union` $\neq 0$, el resultado es $\lvert A \cap B \rvert / \lvert A \cup B \rvert = J(A, B)$.
- Si `union` $= 0$, entonces $A \cup B = \varnothing$, o sea las dos huellas son
  vacías y la función devuelve $0 = J(\varnothing, \varnothing)$ sin dividir por cero.

**Propiedades.**

- **Simétrica:** $J(A, B) = J(B, A)$, porque $\cap$ y $\cup$ son conmutativas.
- **Acotada:** $A \cap B \subseteq A \cup B$ da $0 \leq J \leq 1$.
- **$J = 0$** si y solo si $A \cap B = \varnothing$ (o las dos son vacías).
- **$J = 1$** si y solo si $A = B \neq \varnothing$.

**Comprobacion (ejemplo 1).** $\lvert H_3(d_0) \rvert = \lvert H_3(d_1) \rvert = 4$ y
comparten 2 fragmentos: unión $= 4 + 4 - 2 = 6$ y $J = 2/6 = 0{,}333$.
$\blacksquare$

## 7. `parejas`

**Programa.** El `for` con dos generadores se traduce a
`range(0, n).flatMap(i => range(i + 1, n).map(j => (i, j)))`.

**Correccion.** `flatMap` concatena en el orden de $i$, los bloques
$B_i = \langle (i, j) \mid i < j < n \rangle$ y dentro de cada bloque las
parejas van en orden de $j$. Entonces:

- Cada pareja con $i < j < n$ aparece en el bloque de su $i$.
- **No hay repetidos**: los bloques tienen primera componente distinta y dentro
  de un bloque las segundas componentes son distintas.
- Están en orden lexicográfico.
- Cantidad: $\lvert B_i \rvert = n - 1 - i$ 

$$\sum_{i=0}^{n-1} (n - 1 - i) = \frac{n(n-1)}{2}$$

Con $n \leq 1$ todos los rangos son vacios y el resultado es vacío, que es
$n(n-1)/2 = 0$. $\blacksquare$

## 8. `similitudes`

**Especificación.** Para $0 \leq i, j < \lvert hs \rvert$ en toda pareja de $ps$,

$$\mathrm{similitudes}(hs, ps) = \langle (i, j, J(H_i, H_j)) \mid (i, j) \in ps \rangle$$

en el mismo orden de $ps$.

**Corrección.** Es `ps.map { case (i, j) => (i, j, jaccard(hs(i), hs(j))) }`. Por
la definición de `map` tiene un elemento por pareja, en el mismo orden y por la
corrección de `jaccard` la tercera componente es $J(H_i, H_j)$. Todas las
parejas que se le pasan salen de `parejas(n)` o de `parejasCandidatas`, así que
sus posiciones están en rango. $\blacksquare$

## 9. `indiceInvertido`

**Especificación.** $\mathcal{I}(g) = \{ i \mid g \in H_i \}$, con llaves
exactamente los fragmentos de $\bigcup_i H_i$.

**Programa.** Un `foldLeft` externo recorre las huellas con su posición $m$ y
parte del mapa vacío. En cada huella, un `foldLeft` interno recorre sus
fragmentos $g$ y hace $acc + (g \mapsto acc(g) \cup \{m\})$, con
$acc(g) = \varnothing$ si $g$ no estaba.

**Invariante del recorrido externo.** Después de procesar las huellas
$H_0, \dots, H_{m-1}$, el mapa $idx_m$ cumple

$$idx_m(g) = \{ i < m \mid g \in H_i \} \quad \text{y sus llaves son } \bigcup_{i < m} H_i$$

- **Caso base**, $m = 0$: el mapa vacío cumple el invariante.
- **Paso**: el `foldLeft` interno agrega $m$ al conjunto de cada fragmento
  $g \in H_m$ y no toca los demás. Entonces $idx_{m+1}(g) = idx_m(g) \cup \{m\}$ si
  $g \in H_m$ e $idx_{m+1}(g) = idx_m(g)$ si no. Eso es el invariante para
  $m + 1$.

Con $m = n$ se obtiene $\mathcal{I}$. $\blacksquare$

**El orden de recorrido no importa.** En el recorrido interno cada fragmento se
visita una sola vez y cada paso solo agrega $m$ al conjunto de *su* fragmento,
asi que los pasos de fragmentos distintos no interfieren, cualquier orden de
iteracion del conjunto da el mismo mapa.

**Comprobación (ejemplo 1).** `(el,gato,duerme)` y `(gato,duerme,en)` quedan con
$\{0, 1\}$, y los demás fragmentos con un solo documento.

## 10. `parejasCandidatas`

**Especificación.** Las parejas $(i, j)$ con $i < j$ tales que existe un
fragmento $g$ con $\{i, j\} \subseteq \mathcal{I}(g)$, sin repetir y ordenadas.

**Programa.** El `for` genera, para cada conjunto $D$ de documentos del índice,
las parejas $(i, j)$ con $i, j \in D$ e $i < j$. Luego `distinct` y `sorted`.

**Corrección.**

- *Cada pareja generada es candidata:* sale de un conjunto $D = \mathcal{I}(g)$ que
  contiene a $i$ y a $j$, con $i < j$.
- *Cada pareja candidata se genera:* si $\{i, j\} \subseteq \mathcal{I}(g)$ con
  $i < j$, el `for` la produce al recorrer el conjunto de $g$.
- Una pareja puede salir de varios fragmentos. `distinct` deja una sola copia de
  cada una, y `sorted` las ordena por $(i, j)$.
- Un conjunto de un solo documento no genera ninguna pareja.

El orden con que un `Map` entrega sus entradas no está definido, pero el
resultado final no depende de el: como conjunto es el mismo, y `sorted` fija
un orden único. $\blacksquare$

## 11. `ranking`

**Especificación (1.1.5 del enunciado).** De las mediciones $(i, j, s)$, quedarse
con las que cumplen $s \geq \tau$, ordenarlas de mayor a menor $s$ y truncar a $p$.

**Programa.** `filter(m => m._3 >= umbral)`, luego
`sortBy(m => (-m._3, m._1, m._2))` y `take(p)`.

**Corrección.**

- `filter` deja exactamente las mediciones con $s \geq \tau$.
- La clave $\kappa(i, j, s) = (-s, i, j)$ se compara de forma lexicográfica. Una
  clave menor es una similitud mayor, y a igual similitud decide $(i, j)$ de
  menor a mayor. Por eso `sortBy` pone primero la mayor similitud.
- Como cada pareja $(i, j)$ aparece **una sola vez** (ni `parejas` ni
  `parejasCandidatas` repiten), las claves son todas distintas. Entonces el
  orden es **total y estricto**, y la secuencia ordenada es única.
- `take(p)` toma los $p$ primeros.

**Consecuencia.** `ranking` depende solo del *conjunto* de mediciones, no del
orden en que llegan. Eso es lo que permite comparar el directo con el índice.
$\blacksquare$

**Comprobación.** Con $\tau = 0{,}3$, $p = 2$ y las mediciones $(0,1,0{,}3)$,
$(0,2,0{,}8)$, $(1,2,0{,}8)$, $(1,3,0{,}1)$: pasan las tres primeras, y ordenadas
quedan $(0,2)$, $(1,2)$, $(0,1)$. Truncadas a 2: $(0,2,0{,}8)$ y $(1,2,0{,}8)$.

## 12. La propiedad que sostiene el índice

### Propiedad 2: si $(i, j)$ no es candidata, entonces $J(H_i, H_j) = 0$

*Demostración.* Por contrarrecíproca. Si $J(H_i, H_j) \neq 0$, entonces
$H_i \cap H_j \neq \varnothing$ (por la sección 6, $J = 0$ si y solo si la
intersección es vacía o las dos huellas son vacías). Sea $g \in H_i \cap H_j$.
Por definición de $\mathcal{I}$, $i \in \mathcal{I}(g)$ y $j \in \mathcal{I}(g)$, es
decir, $\{i, j\} \subseteq \mathcal{I}(g)$, y entonces $(i, j)$ es candidata.
$\blacksquare$

### Teorema: `detectarDirecto` y `detectarConIndice` dan el mismo ranking para todo $\tau > 0$

*Demostración.* Sean $hs$ las huellas del corpus, $P_{\text{todas}} = $ `parejas(n)` y
$P_{\text{cand}}$ = `parejasCandidatas(indiceInvertido(hs))`. Hay que ver:

1. **$P_{\text{cand}} \subseteq P_{\text{todas}}$.** Los índices del índice son
   posiciones de $hs$, así que están entre $0$ y $n - 1$, y las parejas candidatas
   tienen $i < j$.
2. **Mismas mediciones por pareja.** Para una pareja que está en las dos listas,
   `similitudes` calcula $J(H_i, H_j)$ con la misma función y las mismas huellas,
   luego da el mismo número.
3. **Lo que el índice descarta no pasa el filtro.** Una medición de $P_{\text{todas}}$
   que no está en $P_{\text{cand}}$ corresponde a una pareja no candidata, y por la
   propiedad 2 su similitud es $0$. Como $\tau > 0$, $0 < \tau$ y el `filter` la
   elimina.

Por 2 y 3, después de `filter(s >= tau)` las dos soluciones tienen **el mismo
conjunto de mediciones**. Por la sección 11, `ranking` depende solo de ese
conjunto, así que los rankings son iguales. $\blacksquare$

**Por qué se pide $\tau > 0$.** Con $\tau = 0$ el filtro $s \geq 0$ deja todas las
mediciones del directo, incluidas las de similitud 0, pero el índice nunca las
calcula. Con el ejemplo 1 y $\tau = 0$, `detectarDirecto` incluye parejas con
similitud 0 y `detectarConIndice` devuelve solo $(0, 1)$.

## 13. Las versiones paralelas dan lo mismo que las secuenciales

En todas, por el lema 3, ejecutar dos cálculos con `parallel` da los mismos
valores que ejecutarlos uno tras otro.

### `huellasPar`

Con $m = \lfloor n / 2 \rfloor$, el corpus es $c = c.\mathrm{take}(m) \mathbin{+\!+} c.\mathrm{drop}(m)$, y
`huellasPar` es $\mathrm{huellas}(c.\mathrm{take}(m)) \mathbin{+\!+} \mathrm{huellas}(c.\mathrm{drop}(m))$.
Como `huellas` es un `map`, por el lema 1 eso es $\mathrm{huellas}(c)$. $\blacksquare$

### `similitudesPar`

**Afirmación.** Para todo tramo $T$ de parejas y todo `corte`,
$\mathrm{aux}(T) = \mathrm{similitudes}(hs, T)$, y por tanto
$\mathrm{similitudesPar}(hs, ps, \text{corte}) = \mathrm{similitudes}(hs, ps)$.

*Demostración, por inducción fuerte sobre $\lvert T \rvert$.* Sea $L = \max(\text{corte}, 1)$.

- **Caso base**, $\lvert T \rvert \leq L$: `aux` llama a `similitudes(hs, T)`.
- **Paso**, $\lvert T \rvert > L \geq 1$, o sea $\lvert T \rvert \geq 2$: por el lema 2,
  $T = u \mathbin{+\!+} v$ con $u$ y $v$ más cortos que $T$. Por hipótesis de
  inducción, $\mathrm{aux}(u) = \mathrm{similitudes}(hs, u)$ y
  $\mathrm{aux}(v) = \mathrm{similitudes}(hs, v)$. El resultado es

$$\mathrm{similitudes}(hs, u) \mathbin{+\!+} \mathrm{similitudes}(hs, v) = \mathrm{similitudes}(hs, u \mathbin{+\!+} v)$$

por el lema 1, porque `similitudes` es un `map`. $\blacksquare$

**Las hojas son una particion.** Por el lema 2, las hojas de la recursión son
tramos consecutivos y disjuntos cuya concatenación es $ps$: **ninguna pareja se
pierde ni se repite**, y se conserva el orden. El resultado no depende de
`corte`: solo cambia cuánto se reparte.

**Los llamados**, con 5 parejas y $L = 2$: `aux(5)` parte en 2 y 3; `aux(2)` es
hoja; `aux(3)` parte en 1 y 2, que son hojas. Las hojas son 2, 1 y 2: suman 5 y
se concatenan en orden.

### `fusionar`

`fusionar(i1, i2)` parte de $i_1$ y, por cada entrada $(g, D)$ de $i_2$, hace
$acc + (g \mapsto acc(g) \cup D)$. Cada $g$ aparece una sola vez en $i_2$ (es un
mapa), así que

$$\mathrm{fusionar}(i_1, i_2)(g) = i_1(g) \cup i_2(g)$$

con $i(g) = \varnothing$ si $g$ no está, y las llaves son la unión de las llaves.
Como $\cup$ es **asociativa y conmutativa** y tiene al conjunto vacío como
neutro, también lo es `fusionar`, con el mapa vacío como neutro. Por eso importa
poco cómo se agrupen las mitades. $\blacksquare$

### `indiceInvertidoPar`

**Afirmación.** $\mathrm{indiceInvertidoPar}(hs) = \mathrm{indiceInvertido}(hs)$.

*Demostración.* Sea $m = \lfloor n / 2 \rfloor$ y $hs = L \mathbin{+\!+} R$ con
$\lvert L \rvert = m$.

- **Mitad izquierda.** Es un prefijo, así que sus posiciones coinciden con las de
  $hs$: $\mathcal{I}_L(g) = \{ i < m \mid g \in H_i \}$.
- **Mitad derecha.** Se indexa como un vector que empieza en cero, así que su
  posición $i'$ corresponde a la posición $m + i'$ de $hs$:
  $\mathcal{I}_R(g) = \{ i' \mid g \in H_{m + i'} \}$. El código **suma $m$** a cada
  posición: $\{ m + i' \mid g \in H_{m + i'} \} = \{ i \geq m \mid g \in H_i \}$.
- **Fusión.** Por la sección anterior, $\mathcal{I}_L(g) \cup (\mathcal{I}_R(g) + m) = \{ i \mid g \in H_i \}$,
  que es $\mathcal{I}(g)$. $\blacksquare$

**Por qué el desplazamiento es indispensable.** Con $H_0 = \{A\}$, $H_1 = \{A, B\}$,
$H_2 = \{B\}$, $H_3 = \{A\}$ y $m = 2$: la mitad derecha da $B \mapsto \{0\}$ y
$A \mapsto \{1\}$. Sin sumar $m$, la fusión daría $A \mapsto \{0, 1\}$ y
$B \mapsto \{0, 1\}$, y el índice diría que $B$ está en los documentos 0 y 1, cuando
en realidad está en 1 y 2. Con el desplazamiento: $A \mapsto \{0, 1, 3\}$ y
$B \mapsto \{1, 2\}$, que es el índice correcto.

### `detectarDirectoPar` y `detectarConIndicePar`

Son la misma composición que las secuenciales, con las piezas paralelas:

$$\mathrm{detectarDirectoPar} = \mathrm{ranking} \circ \mathrm{similitudesPar} \circ (\mathrm{huellasPar}, \mathrm{parejas})$$

$$\mathrm{detectarConIndicePar} = \mathrm{ranking} \circ \mathrm{similitudesPar} \circ (\mathrm{huellasPar}, \mathrm{parejasCandidatas} \circ \mathrm{indiceInvertidoPar})$$

Como $\mathrm{huellasPar} = \mathrm{huellas}$, $\mathrm{similitudesPar} = \mathrm{similitudes}$
e $\mathrm{indiceInvertidoPar} = \mathrm{indiceInvertido}$ (con las mismas
entradas), al sustituir se obtiene `detectarDirecto` y `detectarConIndice`.
$\blacksquare$

**La igualdad es exacta** Ninguna función suma números
decimales en un orden que cambie con el reparto, cada similitud es una división
de dos enteros, calculada por la misma expresión con los mismos datos. Por eso
las pruebas de las versiones paralelas comparan con `==`.

## 14. Terminación

| Función | Por qué termina |
|---|---|
| `fragmentos` | $\lvert r \rvert$ baja en 1 en cada paso, y se detiene cuando $\lvert r \rvert < k$ |
| `similitudesPar` | Cada llamado recursivo trabaja sobre un tramo estrictamente más corto (lema 2), y con $L \geq 1$ un tramo de una pareja no se parte |
| El resto | Recorren colecciones finitas con `map`, `filter`, `foldLeft` y `for`, que consumen la colección elemento a elemento |

```mermaid
flowchart TD
  L1["Lema 1: map y concatenacion"] --> SP["similitudesPar"]
  L1 --> HP["huellasPar"]
  L2["Lema 2: partir un tramo"] --> SP
  F["fragmentos: invariante"] --> HU["huella, Propiedad 1"]
  HU --> IJ["indiceInvertido"]
  IJ --> PC["parejasCandidatas"]
  PC --> P2["Propiedad 2"]
  J["jaccard"] --> P2
  R["ranking: orden total"] --> T["detectarDirecto = detectarConIndice si tau > 0"]
  P2 --> T
  FU["fusionar: union asociativa"] --> IP["indiceInvertidoPar"]
  IJ --> IP
```

## 15. Casos de prueba

Las pruebas son de ScalaTest y se ejecutan con `./gradlew test`. Hay dos grupos:

- **Las del material:** `SimilitudTest.scala` (12) y `SimilitudParTest.scala` (5),
  con los valores de los ejemplos del enunciado.
- **Las propias:** `MisPruebasTest.scala` (66 pruebas secuencial) y
  `MisPruebasParTest.scala` (34 de la paralela) en el paquete `proyecto`, distintos de los del
  material. Cubren casos lmite, valores calculados a mano y propiedades de 
  este informe, la cota de la propiedad 1, la igualdad 
  `detectarDirecto` = `detectarConIndice` para $\tau > 0$ y la igualdad de cada 
  versión paralela con su secuencial para varios valores de `corte`. También 
  se usa `corpusConCopias`, la copia de un documento con una fraccion alta
  de palabras iguales debe quedar de primera en el ranking.

## 16. Resumen

| Funcion | Resultado | Tecnica |
|---|---|---|
| `normalizar` | Devuelve las palabras maximales de letras y digitos en minusculas | Análisis de cada paso |
| `fragmentos` | Devuelve $F_k(ts)$ | Invariante y terminacion |
| `huella`, `huellas` | $H_k(d)$, y $\lvert H_k(d) \rvert \leq t-k+1$ | Imagen de una función |
| `jaccard` | $J(A, B)$ con $J(\varnothing, \varnothing) = 0$ | Inclusión y exclusión |
| `parejas` | Las $n(n-1)/2$ parejas con $i < j$ | Suma de bloques |
| `similitudes` | $J(H_i, H_j)$ por pareja, en orden | Definición de `map` |
| `indiceInvertido` | $\mathcal{I}(g) = \{ i \mid g \in H_i \}$ | Invariante del `foldLeft` |
| `parejasCandidatas` | Las parejas que comparten algún fragmento | Doble inclusión |
| `ranking` | El ranking de 1.1.5, único por orden total | Clave sin empates |
| Directo = índice | Mismo ranking si $\tau > 0$ | Propiedad 2 |
| Funciones `*Par` | Exactamente lo mismo que las secuenciales | Lemas 1 a 3 e inducción |