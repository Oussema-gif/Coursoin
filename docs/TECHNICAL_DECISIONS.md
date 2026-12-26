# Technical decisions

| Choice | Reason | Cost |
|---|---|---|
| Modular Spring application | Dispensing and stock writes commit together. | Modules share release timing. |
| Parallel Flyway histories | PostgreSQL checksums stay valid and new installations run MySQL. | Review both dialects for every change. |
| Calendar and invoice locks | Writers need a current view before checking constraints. | Transactions must stay short. |
| Stock versions | Competing deductions cannot silently overwrite each other. | Users may need to refresh after a conflict. |
| Same-origin Nginx proxy | One browser origin for assets and API. | Manage TLS renewal on the host. |
| Single EC2 instance | Small operational footprint. | Host failure interrupts service. Test off-host restore. |
| Optional monitoring | The core workflow runs without dashboards. | Short local retention. |

Measure latency, connection pressure and recovery time before adding infrastructure. There is no performance or uptime guarantee.
