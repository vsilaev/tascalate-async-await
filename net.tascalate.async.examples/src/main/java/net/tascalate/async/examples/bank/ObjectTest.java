package net.tascalate.async.examples.bank;

import static net.tascalate.async.CallContext.async;
import static net.tascalate.async.CallContext.await;

import java.util.concurrent.CompletionStage;

import net.tascalate.async.async;

public class ObjectTest {
    private ObjectTest(String x) {
        
    }
  
    public static void main(String[] args) {
      new ObjectTest("").test2();
    }
  
    @async
    CompletionStage<String> test1() {
      return async("hello");
    }
  
    @async
    void test2() {
      String s = await(test1());
      System.out.println(s);
      @SuppressWarnings("unused")
      Object tempObject = new ObjectTest(""); //breaks
    }
}
