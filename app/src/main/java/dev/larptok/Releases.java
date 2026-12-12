package dev.larptok;

import java.util.regex.*;

final class Releases {
    static final String VERSION="0.2.0";
    private static final Pattern POST=Pattern.compile("data-post=\"larptokk/([0-9]{1,12})\"");
    private static final Pattern TEXT=Pattern.compile("class=\"tgme_widget_message_text [^\"]*\"[^>]*>(.*?)</div>",Pattern.DOTALL);
    private static final Pattern TAG=Pattern.compile("(?im)^\\s*LarpTok\\s+v?(\\d{1,5}\\.\\d{1,5}\\.\\d{1,5})(?=\\s|$)");
    static boolean newer(String a,String b){
        String[] x=a.split("\\."),y=b.split("\\.");
        for(int i=0;i<3;i++){
            int cmp=Integer.compare(Integer.parseInt(x[i]),Integer.parseInt(y[i]));
            if(cmp!=0)return cmp>0;
        }
        return false;
    }
    static String[] find(String html){
        Matcher posts=POST.matcher(html);
        String version=VERSION,id=null;
        if(!posts.find())throw new IllegalArgumentException();
        do {
            String num=posts.group(1);
            int end=html.indexOf("data-post=",posts.end());
            Matcher body=TEXT.matcher(html.substring(posts.end(),end<0?html.length():end));
            if(!body.find())continue;
            String text=body.group(1).replaceAll("(?i)<br\\s*/?>","\n").replaceAll("<[^>]*>","").replace("&nbsp;"," ");
            Matcher tag=TAG.matcher(text);
            if(tag.find()&&newer(tag.group(1),version)){version=tag.group(1);id=num;}
        }while(posts.find());
        return new String[]{version,id};
    }
}
