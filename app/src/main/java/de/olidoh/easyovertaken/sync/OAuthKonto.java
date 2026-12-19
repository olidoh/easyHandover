package de.olidoh.easyovertaken.sync;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import net.openid.appauth.AuthState;
import net.openid.appauth.AuthorizationException;
import net.openid.appauth.AuthorizationRequest;
import net.openid.appauth.AuthorizationResponse;
import net.openid.appauth.AuthorizationService;
import net.openid.appauth.AuthorizationServiceConfiguration;
import net.openid.appauth.ResponseTypeValues;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Anmeldung per OAuth 2.0 (Authorization Code + PKCE) ueber AppAuth, wie in re.list, AkkuExtend und PicTresor.
 * Fuer SharePoint, OneDrive (Microsoft) und Dropbox.
 */
public final class OAuthKonto {
    /** Muss bei Microsoft und Dropbox als Umleitungs-URI eingetragen sein. */
    public static final String REDIRECT_URI = "de.olidoh.easyovertaken://auth";

    private final String name;
    private final String clientId;
    private final String scope;
    private final String prompt;
    private final Map<String, String> zusatz;
    private final SharedPreferences prefs;
    private final AuthorizationServiceConfiguration config;
    private final Context ctx;
    private AuthorizationService service;
    private AuthState state;

    public OAuthKonto(Context c, String name, String clientId, String authorizeUrl, String tokenUrl,
                      String scope, String prompt, Map<String, String> zusatz) {
        this.ctx = c.getApplicationContext();
        this.name = name;
        this.clientId = clientId == null ? "" : clientId;
        this.scope = scope;
        this.prompt = prompt;
        this.zusatz = zusatz;
        this.prefs = ctx.getSharedPreferences("auth_" + name, Context.MODE_PRIVATE);
        this.config = new AuthorizationServiceConfiguration(Uri.parse(authorizeUrl), Uri.parse(tokenUrl));
        AuthState s = null;
        String json = prefs.getString("state", null);
        if (json != null) {
            try {
                s = AuthState.jsonDeserialize(json);
            } catch (Exception ignored) {
            }
        }
        state = s != null ? s : new AuthState();
    }

    /** Ist eine App-ID eingebaut? Ohne sie laesst sich dieses Ziel nicht verbinden. */
    public boolean verfuegbar() {
        return !clientId.isEmpty();
    }

    public synchronized boolean angemeldet() {
        return state.isAuthorized();
    }

    private synchronized AuthorizationService service() {
        if (service == null) service = new AuthorizationService(ctx);
        return service;
    }

    public Intent anmeldenIntent() {
        AuthorizationRequest.Builder b = new AuthorizationRequest.Builder(config, clientId, ResponseTypeValues.CODE, Uri.parse(REDIRECT_URI));
        if (scope != null) b.setScope(scope);
        if (prompt != null) b.setPrompt(prompt);
        if (zusatz != null && !zusatz.isEmpty()) b.setAdditionalParameters(zusatz);
        return service().getAuthorizationRequestIntent(b.build());
    }

    /** Ergebnis der Anmeldung verarbeiten; fertig wird mit null (Erfolg) oder einer Fehlermeldung aufgerufen. */
    public void ergebnis(Intent data, Consumer<String> fertig) {
        if (data == null) {
            fertig.accept("Anmeldung abgebrochen");
            return;
        }
        AuthorizationResponse resp = AuthorizationResponse.fromIntent(data);
        AuthorizationException ex = AuthorizationException.fromIntent(data);
        if (resp == null) {
            String t = ex == null ? "Anmeldung abgebrochen"
                    : (ex.error != null ? ex.error : "Fehler") + (ex.errorDescription != null ? ": " + ex.errorDescription : "");
            fertig.accept(t);
            return;
        }
        AuthState neu = new AuthState(resp, ex);
        service().performTokenRequest(resp.createTokenExchangeRequest(), (token, e) -> {
            neu.update(token, e);
            if (token != null) {
                synchronized (this) {
                    state = neu;
                    sichern();
                }
                fertig.accept(null);
            } else {
                fertig.accept(e != null && e.errorDescription != null ? e.errorDescription : "Token konnte nicht abgerufen werden");
            }
        });
    }

    /** Gueltiges Zugriffstoken, bei Bedarf erneuert. Nicht im UI-Thread aufrufen. */
    public String token() throws IOException {
        AuthState s;
        synchronized (this) {
            s = state;
        }
        if (!s.isAuthorized()) throw new Speicher.NichtAngemeldetException(name);
        final String[] tok = new String[1];
        final AuthorizationException[] fehler = new AuthorizationException[1];
        CountDownLatch latch = new CountDownLatch(1);
        s.performActionWithFreshTokens(service(), (access, id, ex) -> {
            tok[0] = access;
            fehler[0] = ex;
            latch.countDown();
        });
        try {
            if (!latch.await(60, TimeUnit.SECONDS)) throw new IOException("Zeitüberschreitung bei der Anmeldung");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Abgebrochen");
        }
        synchronized (this) {
            sichern();
        }
        if (tok[0] != null) return tok[0];
        if (fehler[0] != null && fehler[0].type == AuthorizationException.TYPE_OAUTH_TOKEN_ERROR) {
            abmelden();
            throw new Speicher.NichtAngemeldetException(name);
        }
        throw new IOException(fehler[0] != null && fehler[0].getMessage() != null ? fehler[0].getMessage() : "Kein Zugriffstoken");
    }

    public synchronized void abmelden() {
        state = new AuthState();
        sichern();
    }

    private void sichern() {
        prefs.edit().putString("state", state.jsonSerializeString()).apply();
    }
}
