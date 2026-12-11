package org.delcom.ifs25046springbootbimbingan.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.progressbar.ProgressBar;
import org.delcom.ifs25046springbootbimbingan.domain.entity.ThesisStatus;

/** Komponen tampilan bersama: kartu, badge, kartu statistik, progres, dan kerangka halaman autentikasi. */
final class UiKit {

    private UiKit() {
    }

    static H1 pageTitle(String text) {
        H1 title = new H1(text);
        title.addClassName("page-title");
        return title;
    }

    static Div card(Component... children) {
        Div card = new Div(children);
        card.addClassName("card");
        return card;
    }

    static Span badge(String text, String variant) {
        Span badge = new Span(text);
        badge.addClassNames("badge", "badge-" + variant);
        return badge;
    }

    static String statusVariant(ThesisStatus status) {
        return switch (status) {
            case BIMBINGAN -> "blue";
            case REVISI -> "amber";
            case SIDANG -> "purple";
            case SELESAI -> "green";
        };
    }

    static Div statCard(String label, int value) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("stat-label");
        Span valueSpan = new Span(String.valueOf(value));
        valueSpan.addClassName("stat-value");
        Div card = new Div(labelSpan, valueSpan);
        card.addClassName("stat-card");
        return card;
    }

    static Div progress(int percent) {
        ProgressBar bar = new ProgressBar();
        bar.setValue(percent / 100.0);
        Div cell = new Div(bar, new Span(percent + "%"));
        cell.addClassName("progress-cell");
        return cell;
    }

    static Component thumb(String coverPath) {
        if (coverPath == null) {
            return new Span("-");
        }
        Image image = new Image("/uploads/" + coverPath, "Sampul");
        image.addClassName("thumb");
        return image;
    }

    /** Kartu login/daftar bergaya split: panel gradien di kiri, formulir di kanan. */
    static Div authCard(String heroTitle, String heroText, Component... form) {
        Span pill = new Span("Bimbinganta");
        pill.addClassName("brand-pill");
        Div hero = new Div(pill, new H1(heroTitle), new Span(heroText));
        hero.addClassName("auth-hero");
        Div formBox = new Div(form);
        formBox.addClassName("auth-form");
        Div card = new Div(hero, formBox);
        card.addClassName("auth-card");
        return card;
    }
}
