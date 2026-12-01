package com.attendflow.config;

import com.attendflow.model.Notification;
import com.attendflow.model.enums.TypeNotification;
import com.attendflow.repository.NotificationRepository;
import com.attendflow.repository.SeanceRepository;
import com.attendflow.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DonneesDemoTest {

    @Autowired DonneesDemo donneesDemo;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired NotificationRepository notifications;
    @Autowired SeanceRepository seances;

    @Test
    void chaqueDemarrageRemetLEmploiDuTempsAJourSansDoublon() {
        LocalDate debut = LocalDate.now().minusWeeks(1), fin = LocalDate.now().plusWeeks(1);
        seances.deleteAll(seances.findByDateBetweenOrderByDateAscHeureDebutAsc(debut, fin).stream()
                .filter(s -> s.getPresences().isEmpty()).toList());
        long avant = seances.count();

        donneesDemo.run();
        long apres = seances.count();
        assertThat(apres).isGreaterThan(avant);
        assertThat(seances.findByDateBetweenOrderByDateAscHeureDebutAsc(LocalDate.now(), LocalDate.now().plusDays(6))).isNotEmpty();

        donneesDemo.run();
        assertThat(seances.count()).isEqualTo(apres);
    }

    @Test
    void renommeLAncienneEtudianteEtSesMentions() {
        var lina = utilisateurs.findByEmail("lina.ferjani@univ.tn").orElseThrow();
        Long id = lina.getId();
        lina.setEmail(DonneesDemo.ANCIEN_EMAIL);
        lina.setPrenom("X");
        utilisateurs.save(lina);
        var admin = utilisateurs.findByEmail("admin@univ.tn").orElseThrow();
        var n = notifications.save(new Notification(admin, TypeNotification.INFORMATION, "Alerte",
                DonneesDemo.ANCIEN_NOM + " a déposé un justificatif."));

        donneesDemo.run();

        var renommee = utilisateurs.findByEmail("lina.ferjani@univ.tn").orElseThrow();
        assertThat(renommee.getId()).isEqualTo(id);
        assertThat(renommee.getNomComplet()).isEqualTo("Lina Ferjani");
        assertThat(utilisateurs.existsByEmail(DonneesDemo.ANCIEN_EMAIL)).isFalse();
        assertThat(notifications.findById(n.getId()).orElseThrow().getMessage()).isEqualTo("Lina Ferjani a déposé un justificatif.");
    }
}
