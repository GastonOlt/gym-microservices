## gym-microservices

Microservicios del proyecto [crm-gym](https://github.com/GastonOlt/crm-gym).
Cada carpeta es un proyecto Maven independiente.


| Carpeta                    | Descripción                                    | Puerto |
|----------------------------|------------------------------------------------|--------|
| `eureka-server`            | Discovery service (Eureka)                     | 8761   |
| `activemq`                 | Broker ActiveMQ 6.2.10 (Docker)                | 61616, consola 8161 |
| `trainer-workload-service` | Horas de training por trainer y mes (en memoria) | 8081   |

## Estructura de ramas

Cada rama representa una tarea del programa.


| Rama               | Tarea          |
|--------------------|----------------|
|`task-microservices` | Microservices |
|`task-messaging` | Messaging |

