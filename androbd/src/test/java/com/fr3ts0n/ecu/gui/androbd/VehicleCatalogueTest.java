package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import java.io.*;
import static org.junit.Assert.*;
public class VehicleCatalogueTest {
 @Test public void modelsAreCaseInsensitiveAndDeduplicated()throws Exception{
  VehicleCatalogue c=new VehicleCatalogue(new StringReader("BMW\t320i\thttps://vpic.nhtsa.dot.gov/api/\nBMW\t320i\thttps://vpic.nhtsa.dot.gov/api/\n"));
  assertEquals(1,c.size());assertArrayEquals(new String[]{"320i"},c.models("bmw"));assertEquals(0,c.models("unknown").length);
 }
 @Test(expected=IOException.class)public void rejectsUnattributedRows()throws Exception{new VehicleCatalogue(new StringReader("BMW\t320i\tunknown"));}
 @Test public void commentsAndEmptyCatalogueAreValid()throws Exception{assertEquals(0,new VehicleCatalogue(new StringReader("# partial\n")).size());}
}
