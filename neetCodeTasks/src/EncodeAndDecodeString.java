import java.util.ArrayList;
import java.util.List;

public class EncodeAndDecodeString {
    public String encode(String[] strs){
        StringBuilder sb = new StringBuilder();
        for(String s : strs){
            sb.append(s.length() + "#" + s);
        }
        return sb.toString();
    }
    public String[] decode(String str){

        List<String> res = new ArrayList<>();

        for(int i = 0; i<str.length(); ){
            int currentLength = str.charAt(i) - '0';

            while(str.charAt(i + 1) != '#'){
                int digit = str.charAt(i + 1) - '0';
                currentLength = currentLength * 10 + digit;
                i++;
            }

            int start = i + 2;
            int end = start+ currentLength;
            res.add(str.substring(start, end));
            i = end;

        }




        return res.stream().toArray((String[]::new));
    }

}
