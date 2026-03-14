package fr.dolorders.modele.stockage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import fr.dolorders.modele.objet.Article;
import fr.dolorders.modele.service.PreferenceService;

public class ArticleStockageTest {

    @Mock
    private Context context;

    @Mock
    private PreferenceService preferenceService;

    private ArticleStockage stockage;

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        stockage = new ArticleStockage(context);
        injecterChampPrive("preferenceService", preferenceService);
    }

    @Test
    public void sauvegarderArticlesImportes_EcritFichierJson() throws Exception {
        List<Article> articles = new ArrayList<>();
        Article a1 = new Article();
        a1.setId("10");
        a1.setRef("REF_TEST");
        a1.setLabel("Article Test");
        a1.setPrixHT("15.50");
        a1.setTvaTx("20.0");
        articles.add(a1);

        stockage.sauvegarderArticlesImportes(articles);

        verify(preferenceService).ecrireFichier(
                eq("articles_importe.json"),
                contains("\"ref\": \"REF_TEST\"")
        );
    }

    @Test
    public void recupererArticles_CasNominal() throws Exception {
        String json = "[" +
                "{\"id\":\"1\",\"ref\":\"R1\",\"label\":\"L1\",\"price\":\"10\",\"tva_tx\":\"20\"}," +
                "{\"id\":\"2\",\"ref\":\"R2\",\"label\":\"L2\",\"price\":\"20\",\"tva_tx\":\"5.5\"}" +
                "]";

        when(preferenceService.lireFichier("articles_importe.json")).thenReturn(json);

        List<Article> resultat = stockage.recupererArticles();

        assertEquals(2, resultat.size());
        assertEquals("R1", resultat.get(0).getRef());
        assertEquals("L2", resultat.get(1).getRef());
        assertEquals("20", resultat.get(1).getPrixHT());
    }

    @Test
    public void recupererArticles_FichierVide_RetourneListeVide() throws Exception {
        when(preferenceService.lireFichier(anyString())).thenReturn("");

        List<Article> resultat = stockage.recupererArticles();

        assertTrue(resultat.isEmpty());
    }

    @Test
    public void recupererArticles_FichierNull_RetourneListeVide() throws Exception {
        when(preferenceService.lireFichier(anyString())).thenReturn(null);

        List<Article> resultat = stockage.recupererArticles();

        assertTrue(resultat.isEmpty());
    }

    @Test
    public void recupererArticles_JsonInvalide_GereException() throws Exception {
        when(preferenceService.lireFichier(anyString())).thenReturn("{ pas un tableau json ]");

        List<Article> resultat = stockage.recupererArticles();

        assertTrue(resultat.isEmpty());
    }

    private void injecterChampPrive(String nomChamp, Object valeur) throws Exception {
        Field field = ArticleStockage.class.getDeclaredField(nomChamp);
        field.setAccessible(true);
        field.set(stockage, valeur);
    }
}