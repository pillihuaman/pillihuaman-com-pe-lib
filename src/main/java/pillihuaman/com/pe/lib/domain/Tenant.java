package pillihuaman.com.pe.lib.domain;
import lombok.*;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;
import pillihuaman.com.pe.lib.common.AuditEntity;

import java.io.Serializable;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tenant")
public class Tenant implements Serializable {
    private static final long serialVersionUID = 1L;
    private ObjectId id;
    private String name;
    private String domain;

    /**
     * Código corto del tenant (3-6 caracteres, ej. {@code ALM}). Se usa como
     * segmento en la numeración de documentos cuando la configuración declara
     * {@code tenantCodeSource = TENANT_CODE}. Es opcional: si está vacío, los
     * formatos con {@code TENANT_ID_PREFIX} siguen funcionando igual.
     */
    private String shortCode;

    private String landingPage;
    private String description;
    private String baseCurrency;
    private String countryCode;
    private String timeZone;
    private String locale;


    @Getter(lombok.AccessLevel.PUBLIC)
    @Setter
    private boolean active;

    private AuditEntity audit;

    public boolean isActive() {
        return active;
    }
}
