import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

class GroupAnagram {
    // Task create the anagram, meaning put in the same list the wards with same letters
    /*
    Solution, as we have 26 numbers I created the array with size 26 with all zeros.
    Then I go through each character in the word, and convert it into the array index by
    subtracting char 'a'. Then I increase this index by one, meaning that this letter was found.
    After I convert the whole array into string and insert it to the hashMap as key with corresponding index,
    which represents the location in result array list. Then when the word with same letters appears, it will
    be added in the same arrayList

    */


    public static List<List<String>> groupAnagrams(String[] strs) {
        List<List<String>> result = new ArrayList<>();
        HashMap<String, Integer> map = new HashMap<>();
        for(int i =0; i< strs.length; i++){
            int[] count = new int[26];
            for(char c : strs[i].toCharArray()){
                count[c - 'a']++;
            }
            String key = Arrays.toString(count);
            if(map.containsKey(key)){
                int index = map.get(key);
                result.get(index).add(strs[i]);
            }else{
                result.add(new ArrayList<>(List.of(strs[i])));
                map.put(key, result.size() - 1);
            }

        }
        return result;
    }
}



