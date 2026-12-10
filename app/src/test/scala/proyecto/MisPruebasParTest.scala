package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
import SimilitudPar._
@RunWith(classOf[JUnitRunner])
class MisPruebasParTest extends AnyFunSuite {
  def f(palabra: String): Fragmento = Vector(palabra)
  val iguales: Corpus = Vector(
    ("a", Vector("x", "y", "z", "w")),
    ("b", Vector("x", "y", "z", "w")),
    ("c", Vector("p", "q", "r", "s")))
  val cortes = List(1, 2, 3, 7, 16, 128, 100000)

  // huellasPar 
  test("huellasPar: un corpus vacio da un vector vacio") {
    assert(huellasPar(Vector[Documento](), 3) == Vector[Huella]())
  }

  test("huellasPar: un solo documento da lo mismo que huellas") {

    val c: Corpus = Vector(("a", Vector("x", "y", "z", "w")))
    assert(huellasPar(c, 2) == huellas(c, 2))

  }

  test("huellasPar: con un numero impar de documentos coincide con huellas") {
    val c = corpusAlAzar(37, 50, 15)
    assert(huellasPar(c, 3) == huellas(c, 3))

  }

  test("huellasPar: con un numero par de documentos coincide con huellas") {

    val c = corpusAlAzar(40, 50, 15)
    assert(huellasPar(c, 3) == huellas(c, 3))

  }

  test("huellasPar: conserva el orden de los documentos") {
    val c: Corpus = Vector(("a", Vector("x", "y")), ("b", Vector("p", "q")))
    assert(huellasPar(c, 2) == Vector(Set(Vector("x", "y")), Set(Vector("p", "q"))))

  }

  // similitudesPar

  test("similitudesPar: sin parejas devuelve el vector vacio") {

    assert(similitudesPar(huellas(iguales, 2), Vector[Pareja](), 4) == Vector[Medicion]())

  }

  test("similitudesPar: coincide con similitudes para varios cortes") {

    val hs = huellas(corpusAlAzar(30, 40, 12), 3)
    val ps = parejas(30)
    val esperado = similitudes(hs, ps)
    assert(cortes.forall(c => similitudesPar(hs, ps, c) == esperado))

  }

  test("similitudesPar: un corte de cero o negativo se trata como uno y termina") {

    val hs = huellas(iguales, 2)
    val ps = parejas(3)
    assert(similitudesPar(hs, ps, 0) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, -5) == similitudes(hs, ps))

  }

  test("similitudesPar: un corte mayor que las parejas no reparte y da lo mismo") {

    val hs = huellas(iguales, 2)
    assert(similitudesPar(hs, parejas(3), 1000) == similitudes(hs, parejas(3)))

  }

  test("similitudesPar: conserva el orden de las parejas que recibe") {

    val hs: Vector[Huella] = Vector(Set(f("a"), f("b")), Set(f("b"), f("c")), Set(f("z")))
    val r = similitudesPar(hs, Vector((1, 2), (0, 1), (0, 2)), 1)
    assert(r == Vector((1, 2, 0.0), (0, 1, 1.0 / 3.0), (0, 2, 0.0)))

  }


  // fusionar 

  test("fusionar: con el primer indice vacio queda el segundo") {

    val i2: Indice = Map(f("a") -> Set(0, 1))
    assert(fusionar(Map[Fragmento, Set[Int]](), i2) == i2)

  }

  test("fusionar: con el segundo indice vacio queda el primero") {

    val i1: Indice = Map(f("a") -> Set(0, 1))
    assert(fusionar(i1, Map[Fragmento, Set[Int]]()) == i1)

  }

  test("fusionar: fragmentos distintos quedan todos") {

    val i1: Indice = Map(f("a") -> Set(0))
    val i2: Indice = Map(f("b") -> Set(1))
    assert(fusionar(i1, i2) == Map(f("a") -> Set(0), f("b") -> Set(1)))

  }

  test("fusionar: un fragmento en los dos indices une los conjuntos") {

    val i1: Indice = Map(f("a") -> Set(0))
    val i2: Indice = Map(f("a") -> Set(1, 2))
    assert(fusionar(i1, i2) == Map(f("a") -> Set(0, 1, 2)))

  }

  test("fusionar: es conmutativa") {
    val i1: Indice = Map(f("a") -> Set(0), f("b") -> Set(1))
    val i2: Indice = Map(f("b") -> Set(2), f("c") -> Set(3))
    assert(fusionar(i1, i2) == fusionar(i2, i1))

  }

  test("fusionar: es asociativa") {

    val i1: Indice = Map(f("a") -> Set(0))
    val i2: Indice = Map(f("a") -> Set(1), f("b") -> Set(1))
    val i3: Indice = Map(f("b") -> Set(2), f("c") -> Set(2))
    assert(fusionar(fusionar(i1, i2), i3) == fusionar(i1, fusionar(i2, i3)))

  }

  // indiceInvertidoPar 

  test("indiceInvertidoPar: sin huellas el indice es vacio") {

    assert(indiceInvertidoPar(Vector[Huella]()) == Map[Fragmento, Set[Int]]())

  }

  test("indiceInvertidoPar: con una sola huella da lo mismo que el secuencial") {

    val hs: Vector[Huella] = Vector(Set(f("a")))
    assert(indiceInvertidoPar(hs) == Map(f("a") -> Set(0)))

  }

  test("indiceInvertidoPar: la mitad derecha se desplaza a sus posiciones reales") {

    val hs: Vector[Huella] =
      Vector(Set(f("a")), Set(f("a"), f("b")), Set(f("b")), Set(f("a")))
    assert(indiceInvertidoPar(hs) == Map(f("a") -> Set(0, 1, 3), f("b") -> Set(1, 2)))

  }

  test("indiceInvertidoPar: dos huellas iguales dan un conjunto de dos") {

    val hs: Vector[Huella] = Vector(Set(f("a")), Set(f("a")))
    assert(indiceInvertidoPar(hs) == Map(f("a") -> Set(0, 1)))

  }

  test("indiceInvertidoPar: con un numero impar de huellas coincide con el secuencial") {

    val hs = huellas(corpusAlAzar(33, 60, 12), 3)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))

  }

  test("indiceInvertidoPar: con un numero par de huellas coincide con el secuencial") {

    val hs = huellas(corpusAlAzar(40, 60, 12), 3)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))

  }

  // detectarDirectoPar 

  test("detectarDirectoPar: coincide con el directo para varios cortes") {

    val c = corpusConCopias(25, 60, 20, 3, 0.8)
    val esperado = detectarDirecto(c, 3, 0.05, 10)
    assert(cortes.forall(cr => detectarDirectoPar(c, 3, 0.05, 10, cr) == esperado))

  }

  test("detectarDirectoPar: un corpus vacio no da nada") {

    assert(detectarDirectoPar(Vector[Documento](), 2, 0.1, 5, 4) == Vector[Medicion]())

  }

  test("detectarDirectoPar: encuentra la unica pareja identica") {

    assert(detectarDirectoPar(iguales, 2, 0.5, 5, 1) == Vector((0, 1, 1.0)))

  }

  test("detectarDirectoPar: con un umbral alto no queda nada") {

    val c = corpusAlAzar(10, 50, 1000)
    assert(detectarDirectoPar(c, 3, 0.9, 5, 2) == Vector[Medicion]())

  }

  test("detectarDirectoPar: una copia con 90 % de las palabras queda de primera") {

    val c = corpusConCopias(6, 100, 5000, 1, 0.9)
    val r = detectarDirectoPar(c, 3, 0.3, 5, 2)
    assert(r.nonEmpty && r.head._1 == 0 && r.head._2 == 6)

  }

  test("detectarDirectoPar: respeta el tope p") {

    val c = corpusConCopias(10, 60, 20, 4, 0.8)
    assert(detectarDirectoPar(c, 3, 0.0, 3, 5).length == 3)

  }

  // detectarConIndicePar 

  test("detectarConIndicePar: coincide con el secuencial con indice para varios cortes") {

    val c = corpusConCopias(25, 60, 20, 3, 0.8)
    val esperado = detectarConIndice(c, 3, 0.05, 10)
    assert(cortes.forall(cr => detectarConIndicePar(c, 3, 0.05, 10, cr) == esperado))

  }

  test("detectarConIndicePar: da el mismo ranking que el directo paralelo") {

    val c = corpusConCopias(25, 60, 20, 3, 0.8)
    assert(detectarConIndicePar(c, 3, 0.05, 10, 8) == detectarDirectoPar(c, 3, 0.05, 10, 8))
    
  }

  test("detectarConIndicePar: un corpus vacio no da nada") {

    assert(detectarConIndicePar(Vector[Documento](), 2, 0.1, 5, 4) == Vector[Medicion]())

  }

  test("detectarConIndicePar: encuentra la unica pareja identica") {

    assert(detectarConIndicePar(iguales, 2, 0.5, 5, 1) == Vector((0, 1, 1.0)))

  }

  test("detectarConIndicePar: una copia con 90 % de las palabras queda de primera") {

    val c = corpusConCopias(6, 100, 5000, 1, 0.9)
    val r = detectarConIndicePar(c, 3, 0.3, 5, 2)
    assert(r.nonEmpty && r.head._1 == 0 && r.head._2 == 6)

  }

  test("detectarConIndicePar: documentos sin nada en comun no dan nada") {

    val c: Corpus = Vector(("a", Vector("x", "y", "z")), ("b", Vector("p", "q", "r")))
    assert(detectarConIndicePar(c, 2, 0.1, 5, 1) == Vector[Medicion]())

  }
  
}