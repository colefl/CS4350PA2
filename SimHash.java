
import java.util.BitSet;

public class SimHash{

    public SimHash(String embeddingFile, int k){ //instancing
        this.embeddingFile = embeddingFile;
        this.k = k;
    }
    private String embeddingFile;
    private int k;

    //To return all documents in the collection
    String[] allDocs(){
        return null;
    }

    //to return the simhash signature of the document
    BitSet simHashSigDoc(String docName){
        return null;
    }

    //Returns the simhash matrix of the document collection
    BitSet simHashMatrix(){
        return null;
    }

    //Returns the original vector corresponding to the specified document
    double documentVector(String docName){
        return 0.0;
    }

    //Returns the size of the 
    int SigSize(){
        return 0;
    }

    //Returns the exact angular similarity between the original embedding vectors for file 1 and file 2
    double exactAngular(String file1, String file2){
        return 0.0;
    }

    //Estimates the angular similarity between file1 and file2 using only their SimHash signatures. Part of your task is to
    //determine how the SimHash signatures should be used to obtain this estimate.
    double approximateAngular(String file1, String file2){
        return 0.0;
    }

    //Returns the simhash signature of a file
    BitSet simHashSigFile(String fileName){
        return null;
    }
}