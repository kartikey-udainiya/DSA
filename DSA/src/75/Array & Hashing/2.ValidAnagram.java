class Solution {

    //time : O(n+m)
    // space : o(1)
    public boolean isAnagram(String s, String t) {
        // check the length
        if(s.length()!=t.length()){
            return false;
        }

        HashMap<Character,Integer> map1 = new HashMap<>();
        HashMap<Character,Integer> map2 = new HashMap<>();

        for(int i=0 ; i<s.length() ; i++){
            if(map1.containsKey(s.charAt(i))){
                map1.put(s.charAt(i),map1.get(s.charAt(i))+1);
            }else{
                map1.put(s.charAt(i),1);
            }

            if(map2.containsKey(t.charAt(i))){
                map2.put(t.charAt(i),map2.get(t.charAt(i))+1);
            }else{
                map2.put(t.charAt(i),1);
            }
        }

        for(char ch : s.toCharArray()){

            if(!map1.get(ch).equals(map2.get(ch))){
                return false;
            }
        }
        return true;
    }
}


// 2nd method
// time 0 : O(mlogm + nlogn)
// space : O(m+n);
class Solution {
    public boolean isAnagram(String s, String t) {
        // check the length
        if(s.length()!=t.length()){
            return false;
        }

        char[] ch1 = s.toCharArray();
        char[] ch2 = t.toCharArray();

        Arrays.sort(ch1);
        Arrays.sort(ch2);

        return Arrays.equals(ch1,ch2);
    }
}
