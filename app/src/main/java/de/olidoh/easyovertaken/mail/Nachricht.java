package de.olidoh.easyovertaken.mail;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Eine zu sendende E-Mail mit hoechstens einem Anhang. */
public final class Nachricht {
    public final List<String> an = new ArrayList<>();
    public String betreff = "";
    public String text = "";
    /** Optionaler Anhang (PDF). */
    public File anhang;
    public String anhangTyp = "application/pdf";

    public Nachricht(List<String> an, String betreff, String text, File anhang) {
        if (an != null) this.an.addAll(an);
        this.betreff = betreff;
        this.text = text;
        this.anhang = anhang;
    }
}
