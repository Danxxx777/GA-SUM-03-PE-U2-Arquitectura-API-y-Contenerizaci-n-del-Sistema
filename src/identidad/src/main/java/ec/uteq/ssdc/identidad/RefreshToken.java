package ec.uteq.ssdc.identidad;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    private UUID jti;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false, length = 64)
    private String hash;

    @Column(name = "expira_en", nullable = false)
    private OffsetDateTime expiraEn;

    @Column(nullable = false)
    private boolean revocado;

    protected RefreshToken() {
    }

    public RefreshToken(UUID jti, UUID usuarioId, String hash, OffsetDateTime expiraEn) {
        this.jti = jti;
        this.usuarioId = usuarioId;
        this.hash = hash;
        this.expiraEn = expiraEn;
        this.revocado = false;
    }

    public UUID getUsuarioId() { return usuarioId; }
    public String getHash() { return hash; }
    public OffsetDateTime getExpiraEn() { return expiraEn; }
    public boolean isRevocado() { return revocado; }

    public void revocar() { this.revocado = true; }
}
