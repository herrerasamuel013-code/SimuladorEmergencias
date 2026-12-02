# Simulador de atención de emergencias

Proyecto del curso **Análisis de Algoritmos** (Java + NetBeans).

La ciudad es un **grafo dirigido y ponderado**. Las sedes (hospitales, bomberos y policía), los incidentes y los recorridos de las unidades funcionan sobre ese grafo. Las rutas se calculan con **Dijkstra**, cada emergencia se atiende en su propio **hilo** y las emergencias atendidas se guardan en una **lista circular doblemente enlazada** programada desde cero.

**Integrantes:** ______________________  **Grupo:** ______

![Tres emergencias simultáneas](docs/tres-emergencias.png)

---

## Requisitos

- **JDK 11 o superior** (probado con JDK 21).
- **Apache NetBeans** 12 o superior (Maven ya viene incluido).
- Internet la primera vez que se compila, para que Maven descargue JUnit.

## Cómo abrirlo y ejecutarlo en NetBeans

1. Clonar el repositorio o descomprimir el ZIP.
2. En NetBeans, abrir **File → Open Project…**, elegir la carpeta `SimuladorEmergencias` (NetBeans la reconoce como proyecto Maven por el icono de la "m").
3. Abrir el proyecto y pulsar **Run Project (F6)**. La clase principal es `simulador.SimuladorEmergencias`.
4. Para correr las pruebas: clic derecho en el proyecto, luego **Test (Alt+F6)**.

Desde la terminal también se puede ejecutar:

```bash
mvn package
java -jar target/SimuladorEmergencias-1.0.jar
```

## Uso

| Control | Qué hace |
|---|---|
| **Generar emergencia (n/3)** | Crea un incidente de tipo aleatorio (accidente, incendio o asalto) en una intersección aleatoria. Se permite un máximo de 3 por simulación. La 4.ª activación no crea un incidente y avisa del bloqueo. |
| **Nueva simulación** | Genera otra ciudad con sedes aleatorias (entre 1 y 3 de cada tipo) y reinicia el contador y el historial. |
| **Modo prueba: zonas sin ruta** | En la siguiente simulación se crea una intersección **sin salida** y otra **sin entrada**, para demostrar el manejo de "no existe ruta". |
| **Pesos / Nº de vértice** | Muestra u oculta los pesos de las calles y los números de las intersecciones. |
| **Velocidad** | Acelera o frena la animación (de 0.25x a 3x). |
| **Primera / Anterior / Siguiente / Última** | Recorren el historial. «Siguiente» desde el último vuelve al primero y «Anterior» desde el primero va al último. El registro seleccionado se resalta en el mapa. |

**Cómo leer el mapa:**
- Una calle con línea blanca discontinua es de **doble vía**.
- Una calle con flechas es de **una sola vía**, y las flechas indican el sentido.
- El número junto a cada calle es su **peso** (distancia).
- La línea continua de color es la **ruta de ida**; la discontinua es la **ruta de regreso**.

---

## Estructura del código

```
src/main/java/simulador/
├── SimuladorEmergencias.java      ← main
├── grafo/
│   ├── Vertice.java               intersección (id, x, y)
│   ├── Arista.java                calle dirigida con peso
│   ├── Grafo.java                 listas de adyacencia, BFS, conectividad fuerte
│   ├── Dijkstra.java              caminos mínimos
│   └── ResultadoDijkstra.java     distancias + predecesores → reconstrucción de ruta
├── estructuras/
│   └── ListaCircularDoble.java    lista circular doblemente enlazada (propia)
├── modelo/
│   ├── TipoServicio.java          HOSPITAL / BOMBEROS / POLICIA
│   ├── TipoEmergencia.java        ACCIDENTE→hospital, INCENDIO→bomberos, ASALTO→policía
│   ├── EstadoEmergencia.java      ciclo de vida y resultados (incluye "sin ruta")
│   ├── Sede.java, Emergencia.java, Unidad.java
│   └── RegistroEmergencia.java    dato inmutable guardado en el historial
├── simulacion/
│   ├── GeneradorCiudad.java       red vial y sedes aleatorias
│   ├── Ciudad.java
│   ├── CentralEmergencias.java    límite de 3, selección de sedes, hilos, historial
│   ├── AtencionEmergencia.java    Runnable: ida → atención → regreso → registro
│   ├── SeleccionSede.java
│   └── EscuchaSimulacion.java     eventos hacia la interfaz
└── ui/
    ├── VentanaPrincipal.java      ventana, botones, bitácora
    ├── MapaPanel.java             dibujo del grafo y animación
    └── PanelHistorial.java        registro actual + 4 botones de navegación
src/test/java/…                    pruebas JUnit (13 pruebas)
```

---

## Explicación técnica (para la exposición)

### 1. La ciudad como grafo dirigido y ponderado
- **Vértices** = intersecciones (una cuadrícula de 6 × 8 = 48, con un pequeño desplazamiento aleatorio).
- **Aristas** = tramos de calle. Una calle de **doble vía** se guarda como dos aristas (A→B y B→A). Una calle de **una vía** se guarda como una sola arista.
- **Peso** = longitud del tramo × un factor de tráfico aleatorio (de 0.8 a 1.7). Por eso dos calles del mismo largo pueden tener costos distintos, y la ruta más corta **no** coincide con la línea recta.
- Se usan **listas de adyacencia** (`List<List<Arista>>`), que ocupan O(V + E) de memoria.
- **Conectividad:** después de asignar los sentidos, el generador revisa si el grafo es *fuertemente conexo* (un BFS normal y otro con las aristas invertidas). Si no lo es, convierte calles de una vía en doble vía hasta lograrlo. Así toda sede llega a todo punto y puede volver.

### 2. Algoritmo de caminos mínimos: Dijkstra
- Es correcto porque **todos los pesos son positivos**.
- Solo recorre las **aristas salientes** de cada vértice, así que respeta automáticamente el sentido de las calles.
- Usa una cola de prioridad (montículo binario) con eliminación perezosa. Complejidad: **O((V + E) log V)**.
- Guarda `distancia[]` y `previo[]`. La ruta se reconstruye siguiendo `previo` desde el destino hasta el origen.
- Si `distancia[destino] == ∞`, **no hay ruta**. El programa lo informa en la bitácora, lo registra en el historial con el estado *"Sin ruta"* y sigue funcionando.

### 3. Selección de la sede
- **Ida:** se ejecuta Dijkstra **desde cada sede compatible** y se elige la de menor costo hasta el incidente. La bitácora muestra todos los costos, por ejemplo `H1=163, H2=50`.
- **Regreso:** se ejecuta **un solo Dijkstra desde el incidente**, que da el costo hacia todas las sedes compatibles, y se elige la alcanzable más cercana. Por las calles de una vía, el regreso puede tener otra ruta y otro costo, e incluso terminar en **otra sede**. La bitácora indica si es la misma sede de salida o una distinta.

### 4. Hilos (concurrencia)
- Cada clic en «Generar emergencia» crea un `Thread` con un `AtencionEmergencia` (`Runnable`). Hasta 3 hilos trabajan a la vez.
- El hilo calcula las rutas y mueve su unidad arista por arista con `Thread.sleep`. El tiempo en cada tramo es proporcional al peso de la calle.
- **Seguridad con Swing:** los hilos **nunca** tocan componentes Swing.
  - La posición de cada unidad se protege con métodos `synchronized`.
  - Las listas de emergencias activas y de unidades son `CopyOnWriteArrayList`.
  - El mapa se redibuja con un `javax.swing.Timer`, que corre en el hilo de eventos (EDT).
  - Los mensajes de la bitácora y del historial llegan a la interfaz mediante `SwingUtilities.invokeLater`.
- El contador de activaciones y la elección del vértice están en un método `synchronized`, para que dos clics seguidos no superen el límite de 3.
- El grafo no cambia durante la simulación, así que varios hilos pueden ejecutar Dijkstra a la vez sin necesidad de candados.

### 5. Historial: lista circular doblemente enlazada
- Es una implementación propia con nodos `{dato, anterior, siguiente}`. **No** usa ArrayList ni LinkedList.
- Se cumple que `cabeza.anterior == último` y `último.siguiente == cabeza`. Con un solo nodo, ese nodo se apunta a sí mismo. Con la lista vacía, `cabeza == null`.
- `insertarAlFinal` es O(1), porque el último nodo es `cabeza.anterior`.
- Tiene un **cursor** (`actual`) que mueven los botones Primera, Última, Siguiente y Anterior.
- Sus métodos son `synchronized` porque los hilos insertan mientras la interfaz navega.
- El método `enlacesConsistentes()` verifica `n.siguiente.anterior == n` en toda la lista. Lo usan las pruebas, incluida una con 4 hilos que insertan al mismo tiempo.
- Cada registro guarda: identificador, tipo, ubicación, sede de salida (con costo y ruta), sede de regreso (con costo y ruta), costos de todas las candidatas, resultado y horas.

---

## Guía para la demostración (según la rúbrica)

| # | Criterio | Qué mostrar |
|---|---|---|
| 1 | Ciudad como grafo | Mapa con vértices numerados y aristas. Abajo de "Sedes" aparece el conteo de vértices y aristas dirigidas. |
| 2 | Direccionalidad y pesos | Calles con flechas (una vía) y números (pesos). En la bitácora, la ruta de regreso suele ser distinta a la de ida. |
| 3 | Sedes aleatorias | Pulsar «Nueva simulación» varias veces: cambian la cantidad (1 a 3 por tipo) y la ubicación. |
| 4 | Emergencias | Cada clic crea un accidente, incendio o asalto, y le corresponde ambulancia, camión o patrulla. |
| 5 | Sede más cercana por ruta | La línea "costos de ruta hacia Vx: H1=…, H2=…" de la bitácora muestra que se elige el menor costo real. |
| 6 | Ruta de ida animada | Línea continua y unidad en movimiento. |
| 7 | Regreso recalculado | La línea "costos de regreso desde Vx…" y la ruta discontinua. La bitácora indica si la sede es la misma o una distinta. |
| 8 | Concurrencia y límite | Hacer tres clics rápidos: las tres unidades se mueven a la vez. Un cuarto clic muestra el aviso de bloqueo. |
| 9 | Lista circular doble | Panel de historial: "Registro k de n" y los datos completos de cada registro. |
| 10 | Navegación circular | «Siguiente» en el último vuelve al primero y «Anterior» en el primero va al último. |

**Caso "sin ruta":** marcar *Modo prueba*, pulsar *Nueva simulación* y generar emergencias. Las intersecciones marcadas como *sin entrada* o *sin salida* producen los resultados «Sin ruta de ida» o «Sin ruta de regreso», y el programa sigue funcionando.

![Modo prueba: emergencias sin ruta](docs/modo-prueba-sin-ruta.png)

![Historial](docs/historial.png)

## Pruebas automáticas

`src/test/java` contiene 13 pruebas JUnit 4 que verifican:
- la navegación circular, la lista vacía, la lista con un solo nodo y las inserciones concurrentes de la lista circular doble;
- que Dijkstra elige el camino más barato, respeta el sentido de las calles, detecta cuando no hay ruta y no usa la línea recta;
- que la ciudad generada es fuertemente conexa, que hay entre 1 y 3 sedes por tipo en vértices distintos, que se elige la sede de menor costo, que la cuarta emergencia queda bloqueada y que el caso sin ruta no bloquea el programa.
