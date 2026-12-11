class Solution {
    public boolean isBipartite(ArrayList<ArrayList<Integer>> adj) {
        int [] visited = new int[adj.size()];

        return dfs(adj,0,1,visited);
    }
    public boolean dfs(ArrayList<ArrayList<Integer>> adj, int node ,int value, int [] visited){
        visited[node]=-value;

        for(int neighbor : adj.get(node)){
            if(visited[neighbor]==0){
                if(!dfs(adj,neighbor,visited[node],visited)){
                    return false;
                };
            }else if(visited[neighbor]==visited[node]){
                return false;
            }
        }

        return true;
    }
}