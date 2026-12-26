package io.stagetrack.extension;

import io.stagetrack.common.domain.Inputs;
import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;

record OfferUrl(String value,String external) {
    private static final Pattern LINKEDIN=Pattern.compile("/jobs/view/(?:[^/]*-)?([0-9]+)(?:/|$)");

    static OfferUrl parse(String raw) {
        Inputs.url(raw);
        URI uri=URI.create(raw).normalize();
        if(uri.getRawUserInfo()!=null) throw Inputs.bad("Adresse non autorisée.");
        String host=uri.getHost().toLowerCase(Locale.ROOT);
        String scheme=uri.getScheme().toLowerCase(Locale.ROOT);
        int port=uri.getPort();
        String path=uri.getRawPath().replaceFirst("/+$","");
        String base=scheme+"://"+host+(port<0 || port==(scheme.equals("https")?443:80)?"":":"+port)+path;
        String external=null;
        boolean linkedin=host.equals("linkedin.com")||host.endsWith(".linkedin.com");
        boolean indeed=host.matches("(.+\\.)?indeed\\.(com|fr|ca|de|co\\.uk|com\\.au|es|it|be|ch|nl)");
        var match=LINKEDIN.matcher(path);
        if(linkedin && match.find()) external="linkedin:"+match.group(1);
        List<String> keep=new ArrayList<>();
        for(String pair:Objects.toString(uri.getRawQuery(),"").split("&")) {
            if(pair.isBlank()) continue;
            String[] parts=pair.split("=",2);
            String key=parts[0].toLowerCase(Locale.ROOT);
            if(key.startsWith("utm_")||Set.of("trk","trackingid","refid","gclid","fbclid","token","access_token","session","auth","signature").contains(key)) continue;
            if(parts.length==2 && parts[1].matches("[a-zA-Z0-9_-]{1,120}")) {
                if(linkedin && key.equals("currentjobid")) external="linkedin:"+parts[1];
                if(indeed && Set.of("jk","vjk").contains(key)) external="indeed:"+parts[1];
            }
            keep.add(pair);
        }
        Collections.sort(keep);
        return new OfferUrl(base+(keep.isEmpty()?"":"?"+String.join("&",keep)),external);
    }
}
