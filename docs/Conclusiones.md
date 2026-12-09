# Conclusiones

**Lo que resultó distinto de lo esperado.** Con 200 documentos el índice solamente aceleró 3,10
veces y el paralelismo solamente 6,81 pero los dos juntos dieron 3,86 que es menos que
el paralelismo solamente. Con 50 documentos, la solucion con índice en paralelo fue
más lenta que la solucion secuencial. Cuando medí cada etapa me di cuenta que cuando el
índice descarta el 91% de las parejas, la parte que si se reparte bien
queda en solo el 48% del tiempo, y `indiceInvertidoPar` tardó más 
(167,59 ms) que la forma secuencial (96,96 ms).

**Qué cambiaría.** Creo que no haria el indice partiendolo
en dos para despues juntarlos, ya que juntarlos obliga a recorrer un indice
entero de forma secuencial y sumar el desplazamiento a cada posicion de la mitad
derecha y ese trabajo extra me costó mas de lo que me ahorró. Mas bien repartiría
por fragmentos o dejaría el indice secuencial y repartiría solamente la comparación de
parejas que fue la etapa que mejor escaló (5,10 veces). También repartiría
`parejasCandidatas`, que es cerca del 10% del tiempo.

**Dónde está el límite.** El indice va descartando parejas, pero con el vocabulario y
el tamaño de fragmento fijos la fracción que sobrevive no baja cuando el
corpus crece: fue cerca del 9% entre 50 y 400 documentos, por eso las parejas
candidatas siguen creciendo con el cuadrado de $n$. Extrapolando, sin haberlo
medido: con 10000 documentos esto podria ser 4,5 millones de candidatas mas o menos del
orden de 100 segundos con la velocidad que medí y con 100000 serían unos 450
millones, que son como 3 horas. Antes de eso se me va toda la memoria del pc, porque el indice
guarda todos los fragmentos como un vector de palabras: con 400 documentos son unos
200000 fragmentos y con 100000 documentos son casi 50 millones. Para
pasar de ahi habría que cambiar la representacion. Como por ejemplo guardar un
número hash por fragmento.

**Qué quedó sin resolver.** No medí por separado cuanto cuesta cada parte
dentro de `indiceInvertidoPar` (desplazar posiciones, fusionar, recolector de
basura) Entonces solamente tengo una suposición en el tema de por qué es lenta. 
Cada experimento usó un corpus al azar diferente y 5 repeticiones entonces las
diferencias pequeñas como entre los cortes 8, 32 y 128, no son concluyentes.
Y solo usé texto sintético al azar, si fuera texto real, con palabras
frecuentes, la fraccion de parejas candidatas no sería esa misma y tampoco sé
cual sería el cambio exactamente.