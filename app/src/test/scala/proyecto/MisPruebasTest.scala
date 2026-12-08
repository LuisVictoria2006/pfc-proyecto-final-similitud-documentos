package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
@RunWith(classOf[JUnitRunner])
class MisPruebasTest extends AnyFunSuite {

  val eps = 1e-9
  def f(palabra: String): Fragmento = Vector(palabra)
  val iguales: Corpus = Vector(
    ("a", Vector("x", "y", "z", "w")),
    ("b", Vector("x", "y", "z", "w")),
    ("c", Vector("p", "q", "r", "s")))
  val parciales: Corpus = Vector(
    ("a", Vector("x", "y", "z", "w")),
    ("b", Vector("x", "y", "z", "q")))

  val tres: Corpus = Vector(
    ("a", Vector("x", "y", "z")),
    ("b", Vector("x", "y", "z")),
    ("c", Vector("x", "y", "z")))

  // normalizar 

  test("normalizar: quita signos y baja a minusculas") {
    assert(normalizar("Hola, MUNDO!") == Vector("hola", "mundo"))
  }

  test("normalizar: el texto vacio da el vector vacio") {

    assert(normalizar("") == Vector[String]())
  }

  test("normalizar: los espacios repetidos no producen palabras vacias") {

    assert(normalizar("  a   b  ") == Vector("a", "b"))
  }

  test("normalizar: el guion y el guion bajo separan palabras") {
    assert(normalizar("uno-dos_tres") == Vector("uno", "dos", "tres"))
  }

  test("normalizar: los digitos se conservan") {
    assert(normalizar("Version 2 del 2026") == Vector("version", "2", "del", "2026"))
  }

  test("normalizar: un texto solo de signos da el vector vacio") {
    
    assert(normalizar("?!...,;") == Vector[String]())
  }

  // fragmentos


  test("fragmentos: con k = 1 cada palabra es un fragmento") {
    assert(fragmentos(Vector("a", "b", "c"), 1) == Vector(f("a"), f("b"), f("c")))
  }
  test("fragmentos: con menos de k palabras no hay ninguno") {
    assert(fragmentos(Vector("a", "b"), 3) == Vector[Fragmento]())
  }
  test("fragmentos: con exactamente k palabras hay uno solo") {
    assert(fragmentos(Vector("a", "b", "c"), 3) == Vector(Vector("a", "b", "c")))
  }

  test("fragmentos: un vector vacio da el vector vacio") {
    assert(fragmentos(Vector[String](), 2) == Vector[Fragmento]())
  }
  test("fragmentos: hay t - k + 1 aunque todos sean iguales") {
    val r = fragmentos(Vector("x", "x", "x", "x", "x"), 2)
    assert(r.length == 4 && r.forall(g => g == Vector("x", "x")))
  }

  test("fragmentos: con k menor que 1 devuelve el vector vacio") {
    assert(fragmentos(Vector("a", "b"), 0) == Vector[Fragmento]())
  }

  // Huella

  test("huella: un fragmento repetido cuenta una sola vez") {
    val d: Documento = ("r", Vector("a", "b", "a", "b", "a"))
    assert(huella(d, 2) == Set(Vector("a", "b"), Vector("b", "a")))
  }

  test("huella: con menos de k palabras es el conjunto vacio") {
    val d: Documento = ("c", Vector("a", "b"))
    assert(huella(d, 3) == Set[Fragmento]())
  }

  test("huella: con k = 1 son las palabras distintas") {
    val d: Documento = ("s", Vector("a", "b", "a", "c"))
    assert(huella(d, 1) == Set(f("a"), f("b"), f("c")))
  }

  test("huella: nunca tiene mas de t - k + 1 fragmentos") {
    val d: Documento = ("t", Vector("a", "b", "c", "a", "b"))
    assert(huella(d, 2).size == 3 && huella(d, 2).size <= 5 - 2 + 1)
  }
  test("huella: sin repetidos tiene exactamente t - k + 1 fragmentos") {
    val d: Documento = ("u", Vector("a", "b", "c", "d"))
    assert(huella(d, 2).size == 3 && huella(d, 2).contains(Vector("b", "c")))
  }

  // huellas 

  test("huellas: un corpus vacio da un vector vacio") {
    assert(huellas(Vector[Documento](), 2) == Vector[Huella]())
  }
  test("huellas: una huella por documento y en el mismo orden") {
    val c: Corpus = Vector(("x", Vector("a", "b", "c")), ("y", Vector("a", "b")))
    assert(huellas(c, 2) ==
      Vector(Set(Vector("a", "b"), Vector("b", "c")), Set(Vector("a", "b"))))
  }

  test("huellas: si k supera a todos los documentos todas quedan vacias") {
    val c: Corpus = Vector(("x", Vector("a")), ("y", Vector("b", "c")))
    assert(huellas(c, 5) == Vector(Set[Fragmento](), Set[Fragmento]()))
  }
  test("huellas: dos documentos con las mismas palabras tienen la misma huella") {
    val c: Corpus = Vector(("x", Vector("a", "b", "c")), ("y", Vector("a", "b", "c")))
    val hs = huellas(c, 2)
    assert(hs(0) == hs(1))
  }

  test("huellas: coincide con huella aplicada documento por documento") {
    val c = iguales
    assert(huellas(c, 2) == Vector(huella(c(0), 2), huella(c(1), 2), huella(c(2), 2)))
  }

  // jaccard ------------------------------------------------------------------

  test("jaccard: dos huellas iguales y no vacias dan 1") {
    val h: Huella = Set(f("a"), f("b"))
    assert(jaccard(h, h) == 1.0)
  }
  test("jaccard: dos huellas sin nada en comun dan 0") {
    assert(jaccard(Set(f("a")), Set(f("b"))) == 0.0)
  }
  test("jaccard: dos huellas vacias dan 0 y no dividen por cero") {
    assert(jaccard(Set[Fragmento](), Set[Fragmento]()) == 0.0)
  }
  test("jaccard: una huella vacia y una no vacia dan 0") {
    assert(jaccard(Set[Fragmento](), Set(f("a"))) == 0.0)
  }

  test("jaccard: dos de cuatro fragmentos en comun dan 0.5") {
    val a: Huella = Set(f("a"), f("b"), f("c"))
    val b: Huella = Set(f("b"), f("c"), f("d"))
    assert(math.abs(jaccard(a, b) - 0.5) < eps)
  }

  test("jaccard: es simetrica y un subconjunto de la mitad da 0.5") {
    val a: Huella = Set(f("a"), f("b"))
    val b: Huella = Set(f("a"), f("b"), f("c"), f("d"))
    assert(jaccard(a, b) == jaccard(b, a) && math.abs(jaccard(a, b) - 0.5) < eps)
  }

  // parejas 

  test("parejas: con cero documentos no hay parejas") {
    assert(parejas(0) == Vector[Pareja]())
  }

  test("parejas: con un documento no hay parejas") {
    assert(parejas(1) == Vector[Pareja]())
  }

  test("parejas: con dos documentos hay una") {
    assert(parejas(2) == Vector((0, 1)))
  }
  test("parejas: con cuatro documentos salen las seis en orden") {
    assert(parejas(4) == Vector((0, 1), (0, 2), (0, 3), (1, 2), (1, 3), (2, 3)))
  }
  test("parejas: con siete documentos hay 21, todas con i < j y sin repetir") {
    val ps = parejas(7)
    assert(ps.length == 21 && ps.toSet.size == 21 && ps.forall(p => p._1 < p._2))
  }

  // similitudes 

  test("similitudes: sin parejas devuelve el vector vacio") {
    assert(similitudes(huellas(iguales, 2), Vector[Pareja]()) == Vector[Medicion]())

  }

  test("similitudes: dos documentos identicos dan 1") {
    assert(similitudes(huellas(iguales, 2), Vector((0, 1))) == Vector((0, 1, 1.0)))
  }

  test("similitudes: dos documentos sin nada en comun dan 0") {
    assert(similitudes(huellas(iguales, 2), Vector((0, 2))) == Vector((0, 2, 0.0)))
  }

  test("similitudes: conserva el orden de las parejas que recibe") {
    val hs: Vector[Huella] = Vector(Set(f("a"), f("b")), Set(f("b"), f("c")), Set(f("z")))
    val r = similitudes(hs, Vector((1, 2), (0, 1), (0, 2)))
    assert(r == Vector((1, 2, 0.0), (0, 1, 1.0 / 3.0), (0, 2, 0.0)))
  }
  test("similitudes: usa las posiciones de las huellas, no los ids") {
    val r = similitudes(huellas(parciales, 2), Vector((0, 1)))
    assert(r.length == 1 && math.abs(r(0)._3 - 0.5) < eps)

  }

  // indiceInvertido 
  test("indiceInvertido: sin huellas el indice es vacio") {
    assert(indiceInvertido(Vector[Huella]()) == Map[Fragmento, Set[Int]]())
  }

  test("indiceInvertido: con una huella cada fragmento apunta al documento 0") {
    assert(indiceInvertido(Vector(Set(f("a"), f("b")))) ==
      Map(f("a") -> Set(0), f("b") -> Set(0)))
  }

  test("indiceInvertido: un fragmento en tres documentos da un conjunto de tres") {
    val hs: Vector[Huella] = Vector(Set(f("a"), f("b")), Set(f("b")), Set(f("b"), f("c")))
    assert(indiceInvertido(hs) ==
      Map(f("a") -> Set(0), f("b") -> Set(0, 1, 2), f("c") -> Set(2)))
  }

  test("indiceInvertido: una huella vacia no aporta fragmentos pero ocupa posicion") {
    val hs: Vector[Huella] = Vector(Set[Fragmento](), Set(f("a")))
    assert(indiceInvertido(hs) == Map(f("a") -> Set(1)))

  }

  test("indiceInvertido: las llaves son todos los fragmentos de todas las huellas") {
    val hs = huellas(iguales, 2)
    assert(indiceInvertido(hs).keySet == hs.flatten.toSet)

  }

  // parejasCandidatas 

  test("parejasCandidatas: un indice vacio no da parejas") {
    assert(parejasCandidatas(Map[Fragmento, Set[Int]]()) == Vector[Pareja]())
  }
  test("parejasCandidatas: si cada fragmento esta en un solo documento no hay parejas") {
    assert(parejasCandidatas(Map(f("a") -> Set(0), f("b") -> Set(1))) == Vector[Pareja]())
  }

  test("parejasCandidatas: un conjunto de dos documentos da una pareja") {
    assert(parejasCandidatas(Map(f("a") -> Set(0, 2))) == Vector((0, 2)))
  }

  test("parejasCandidatas: una pareja que sale de varios fragmentos aparece una vez") {

    val idx = Map(f("a") -> Set(0, 1), f("b") -> Set(0, 1))
    assert(parejasCandidatas(idx) == Vector((0, 1)))

  }

  test("parejasCandidatas: salen ordenadas y sin repetir") {

    val idx = Map(f("a") -> Set(2, 3), f("b") -> Set(0, 1, 3))
    assert(parejasCandidatas(idx) == Vector((0, 1), (0, 3), (1, 3), (2, 3)))

  }

  // ranking 

  test("ranking: si nada alcanza el umbral queda vacio") {
    val ms: Vector[Medicion] = Vector((0, 1, 0.2), (0, 2, 0.1))
    assert(ranking(ms, 0.5, 10) == Vector[Medicion]())
  }

  test("ranking: el umbral es inclusivo") {
    assert(ranking(Vector((0, 1, 0.5)), 0.5, 5) == Vector((0, 1, 0.5)))
  }

  test("ranking: con p = 0 no devuelve nada") {
    assert(ranking(Vector((0, 1, 0.9)), 0.0, 0) == Vector[Medicion]())
  }

  test("ranking: los empates se rompen por posicion") {
    val ms: Vector[Medicion] = Vector((1, 2, 0.5), (0, 3, 0.5), (0, 1, 0.5))
    assert(ranking(ms, 0.0, 10) == Vector((0, 1, 0.5), (0, 3, 0.5), (1, 2, 0.5)))
  }

  test("ranking: no depende del orden en que llegan las mediciones") {

    val ms: Vector[Medicion] =
      Vector((0, 1, 0.3), (0, 2, 0.8), (1, 2, 0.8), (1, 3, 0.1), (2, 3, 0.3))
    assert(ranking(ms, 0.2, 3) == ranking(ms.reverse, 0.2, 3))

  }

  test("ranking: trunca a las p mejores") {

    val ms: Vector[Medicion] = Vector((0, 1, 0.2), (0, 2, 0.9), (1, 2, 0.6))
    assert(ranking(ms, 0.0, 2) == Vector((0, 2, 0.9), (1, 2, 0.6)))

  }

  // detectarDirecto 

  test("detectarDirecto: encuentra la unica pareja identica") {
    assert(detectarDirecto(iguales, 2, 0.5, 5) == Vector((0, 1, 1.0)))
  }
  test("detectarDirecto: un corpus vacio no da nada") {
    assert(detectarDirecto(Vector[Documento](), 2, 0.1, 5) == Vector[Medicion]())

  }
  test("detectarDirecto: un solo documento no tiene parejas") {
    assert(detectarDirecto(Vector(("a", Vector("x", "y", "z"))), 2, 0.1, 5) == Vector[Medicion]())

  }
  test("detectarDirecto: la similitud parcial pasa o no pasa segun el umbral") {
    assert(detectarDirecto(parciales, 2, 0.5, 5) == Vector((0, 1, 0.5)))
    assert(detectarDirecto(parciales, 2, 0.6, 5) == Vector[Medicion]())

  }
  test("detectarDirecto: el tope p trunca y los empates van por posicion") {
    assert(detectarDirecto(tres, 2, 0.5, 2) == Vector((0, 1, 1.0), (0, 2, 1.0)))
    
  }
  test("detectarDirecto: una copia con 90 % de las palabras queda de primera") {
    val c = corpusConCopias(5, 100, 5000, 1, 0.9)
    val r = detectarDirecto(c, 3, 0.3, 5)
    assert(r.nonEmpty && r.head._1 == 0 && r.head._2 == 5)

  }

  // detectarConIndice 

  test("detectarConIndice: encuentra la unica pareja identica") {
    assert(detectarConIndice(iguales, 2, 0.5, 5) == Vector((0, 1, 1.0)))
  }
  test("detectarConIndice: un corpus vacio no da nada") {
    assert(detectarConIndice(Vector[Documento](), 2, 0.1, 5) == Vector[Medicion]())
  }
  test("detectarConIndice: documentos sin fragmentos en comun no dan nada") {
    val c: Corpus = Vector(("a", Vector("x", "y", "z")), ("b", Vector("p", "q", "r")))
    assert(detectarConIndice(c, 2, 0.1, 5) == Vector[Medicion]())
  }
  test("detectarConIndice: la similitud parcial pasa o no pasa segun el umbral") {
    assert(detectarConIndice(parciales, 2, 0.5, 5) == Vector((0, 1, 0.5)))
    assert(detectarConIndice(parciales, 2, 0.6, 5) == Vector[Medicion]())

  }
  test("detectarConIndice: da el mismo ranking que el directo con un umbral positivo") {
    val c = corpusConCopias(8, 80, 30, 2, 0.7)
    assert(detectarConIndice(c, 3, 0.05, 10) == detectarDirecto(c, 3, 0.05, 10))

  }
  test("detectarConIndice: con umbral 0 no incluye las parejas de similitud cero") {
    assert(detectarDirecto(iguales, 2, 0.0, 10).length == 3)
    assert(detectarConIndice(iguales, 2, 0.0, 10).length == 1)

  }
  
}