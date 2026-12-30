package tn.assurance.sinistre.resource;

import java.util.List;

public class PageDto {

    public int page;
    public int taille;
    public long total;
    public List<SinistreDto> contenu;
}
