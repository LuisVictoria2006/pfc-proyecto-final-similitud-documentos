package proyecto

import org.scalameter._
import Similitud._
import SimilitudPar._
object App {

  val ejemplo1: Corpus = Vector(
    ("d0", normalizar("el gato duerme en el sofa")),
    ("d1", normalizar("el gato duerme en la alfombra")),
    ("d2", normalizar("la lluvia moja el parque")))
  val ejemplo2: Corpus = Vector(
    ("e0", normalizar("la funcion recursiva termina cuando llega al caso base")),
    ("e1", normalizar("toda funcion recursiva termina cuando llega al caso base")),
    ("e2", normalizar("el paralelismo divide el trabajo en tareas independientes")),
    ("e3", normalizar("el paralelismo divide el trabajo en hilos independientes")))
  val umbral = 0.05
  val tope = 20
  val corteBase = 128
  val largoBase = 500
  val vocabBase = 40
  val fragBase = 4

  def medir[A](cuerpo: => A): Double =
    config(
      Key.exec.minWarmupRuns := 3,
      Key.exec.maxWarmupRuns := 10,
      Key.exec.benchRuns := 5,
      Key.verbose := false)
      .withWarmer(new Warmer.Default)
      .measure { cuerpo }
      .value
  def dos(x: Double): String = "%.2f".formatLocal(java.util.Locale.US, x)
  def uno(x: Double): String = "%.1f".formatLocal(java.util.Locale.US, x)
  def fila(celdas: List[String]): String = celdas.mkString("| ", " | ", " |")
  def encabezado(titulos: List[String]): Unit = {

    println(fila(titulos))
    println(fila(titulos.map(x => "---")))

  }
  def ganancia(tSec: Double, tPar: Double): String =
    uno(100.0 * (1.0 - tPar / tSec))
  def ejemplos(): Unit = {

    println("Ejemplo 1, k = 3, umbral = 0.1")
    println("  directo:    " + detectarDirecto(ejemplo1, 3, 0.1, 10))
    println("  con indice: " + detectarConIndice(ejemplo1, 3, 0.1, 10))
    println("Ejemplo 2, k = 3, umbral = 0.1")
    println("  directo:    " + detectarDirecto(ejemplo2, 3, 0.1, 10))
    println("  con indice: " + detectarConIndice(ejemplo2, 3, 0.1, 10))
    println("Las versiones paralelas, con corte 2")
    println("  directo:    " + detectarDirectoPar(ejemplo2, 3, 0.1, 10, 2))
    println("  con indice: " + detectarConIndicePar(ejemplo2, 3, 0.1, 10, 2))

  }

  def supervivencia(): Unit = {

    println("Fraccion de parejas que sobrevive al indice (n = 100, t = 500)")
    encabezado(List("v", "k", "Candidatas", "Totales", "Sobreviven (%)"))
    val casos = for {

      v <- List(20, 40, 80, 160)
      k <- List(3, 4, 5)
    } yield (v, k)
    casos.foreach { case (v, k) =>
      val c = corpusAlAzar(100, largoBase, v)
      val candidatas = parejasCandidatas(indiceInvertido(huellas(c, k))).length
      val total = 100 * 99 / 2
      println(fila(List(v.toString, k.toString, candidatas.toString,
        total.toString, uno(100.0 * candidatas / total))))

    }

  }

  def tabla1(): Unit = {

    println("Tabla 1: detectarDirecto contra detectarDirectoPar " +
      "(t = 500, v = 40, k = 4, corte = 128)")
    encabezado(List("Docs n", "Secuencial (ms)", "Paralela (ms)",
      "Aceleracion (x)", "Ganancia (%)"))
    List(50, 100, 200, 400).foreach { n =>
      val c = corpusAlAzar(n, largoBase, vocabBase)
      val tSec = medir(detectarDirecto(c, fragBase, umbral, tope))
      val tPar = medir(detectarDirectoPar(c, fragBase, umbral, tope, corteBase))
      println(fila(List(n.toString, dos(tSec), dos(tPar), dos(tSec / tPar),
        ganancia(tSec, tPar))))

    }
  }

  def tabla2(): Unit = {

    println("Tabla 2: detectarDirecto contra detectarConIndice, ambos " +
      "secuenciales (t = 500, v = 40, k = 4)")
    encabezado(List("Docs n", "Parejas totales", "Candidatas", "Directo (ms)",
      "Con indice (ms)", "Aceleracion (x)"))
    List(50, 100, 200, 400).foreach { n =>
      val c = corpusAlAzar(n, largoBase, vocabBase)
      val candidatas =
        parejasCandidatas(indiceInvertido(huellas(c, fragBase))).length
      val tDirecto = medir(detectarDirecto(c, fragBase, umbral, tope))
      val tIndice = medir(detectarConIndice(c, fragBase, umbral, tope))
      println(fila(List(n.toString, (n * (n - 1) / 2).toString,
        candidatas.toString, dos(tDirecto), dos(tIndice),
        dos(tDirecto / tIndice))))
    }
  }

  def tabla3(): Unit = {

    println("Tabla 3: detectarConIndice contra detectarConIndicePar " +
      "(t = 500, v = 40, k = 4, corte = 128)")
    encabezado(List("Docs n", "Secuencial (ms)", "Paralela (ms)",
      "Aceleracion (x)", "Ganancia (%)"))
    List(50, 100, 200, 400).foreach { n =>
      val c = corpusAlAzar(n, largoBase, vocabBase)
      val tSec = medir(detectarConIndice(c, fragBase, umbral, tope))
      val tPar = medir(detectarConIndicePar(c, fragBase, umbral, tope, corteBase))
      println(fila(List(n.toString, dos(tSec), dos(tPar), dos(tSec / tPar),
        ganancia(tSec, tPar))))
    }

  }


  def tamano(): Unit = {

    println("Efecto del largo t: directo contra directo paralelo " +
      "(n = 200, v = 40, k = 4, corte = 128)")
    encabezado(List("Palabras t", "Secuencial (ms)", "Paralela (ms)",
      "Aceleracion (x)", "Ganancia (%)"))
    List(300, 500, 1000).foreach { t =>
      val c = corpusAlAzar(200, t, vocabBase)
      val tSec = medir(detectarDirecto(c, fragBase, umbral, tope))
      val tPar = medir(detectarDirectoPar(c, fragBase, umbral, tope, corteBase))
      println(fila(List(t.toString, dos(tSec), dos(tPar), dos(tSec / tPar),
        ganancia(tSec, tPar))))
    }

  }

  def corte(): Unit = {
    println("Curva del corte (n = 200, t = 500, v = 40, k = 4)")
    val c = corpusAlAzar(200, largoBase, vocabBase)
    val tDirecto = medir(detectarDirecto(c, fragBase, umbral, tope))
    val tIndice = medir(detectarConIndice(c, fragBase, umbral, tope))
    println("Referencia secuencial: directo " + dos(tDirecto) +
      " ms, con indice " + dos(tIndice) + " ms")
    encabezado(List("Corte", "Directo par (ms)", "Aceleracion directo (x)",
      "Con indice par (ms)", "Aceleracion indice (x)"))
    List(8, 32, 128, 512, 2048, 8192, 32768).foreach { cr =>
      val pDirecto = medir(detectarDirectoPar(c, fragBase, umbral, tope, cr))
      val pIndice = medir(detectarConIndicePar(c, fragBase, umbral, tope, cr))
      println(fila(List(cr.toString, dos(pDirecto), dos(tDirecto / pDirecto),
        dos(pIndice), dos(tIndice / pIndice))))

    }

  }

  def etapas(): Unit = {

    println("Tiempo de cada etapa de la solucion con indice " +
      "(n = 400, t = 500, v = 40, k = 4)")
    val c = corpusAlAzar(400, largoBase, vocabBase)
    val hs = huellas(c, fragBase)
    val idx = indiceInvertido(hs)
    val candidatas = parejasCandidatas(idx)
    val ss = similitudes(hs, candidatas)
    println("Parejas candidatas: " + candidatas.length + " de " + (400 * 399 / 2))
    val tHuellas = medir(huellas(c, fragBase))
    val tHuellasPar = medir(huellasPar(c, fragBase))
    val tIndice = medir(indiceInvertido(hs))
    val tIndicePar = medir(indiceInvertidoPar(hs))
    val tCandidatas = medir(parejasCandidatas(idx))
    val tSimil = medir(similitudes(hs, candidatas))
    val tSimilPar = medir(similitudesPar(hs, candidatas, corteBase))
    val tRanking = medir(ranking(ss, umbral, tope))
    val total = tHuellas + tIndice + tCandidatas + tSimil + tRanking
    def porcentaje(x: Double): String = uno(100.0 * x / total)
    encabezado(List("Etapa", "Secuencial (ms)", "Paralela (ms)",
      "% del total secuencial"))
    println(fila(List("huellas", dos(tHuellas), dos(tHuellasPar),
      porcentaje(tHuellas))))
    println(fila(List("indiceInvertido", dos(tIndice), dos(tIndicePar),
      porcentaje(tIndice))))
    println(fila(List("parejasCandidatas", dos(tCandidatas), "no se reparte",
      porcentaje(tCandidatas))))
    println(fila(List("similitudes (candidatas)", dos(tSimil), dos(tSimilPar),
      porcentaje(tSimil))))
    println(fila(List("ranking", dos(tRanking), "no se reparte",
      porcentaje(tRanking))))

  }

  def main(args: Array[String]): Unit = {

    println("Nucleos disponibles: " + Runtime.getRuntime.availableProcessors)
    args.headOption.getOrElse("ejemplos") match {

      case "supervivencia" => supervivencia()
      case "tabla1" => tabla1()
      case "tabla2" => tabla2()
      case "tabla3" => tabla3()
      case "tamano" => tamano()
      case "corte" => corte()
      case "etapas" => etapas()
      case "todo" => {

        supervivencia()
        tabla1()
        tabla2()
        tabla3()
        tamano()
        corte()
        etapas()

      }
      case _ => ejemplos()

    }

  }
  
}