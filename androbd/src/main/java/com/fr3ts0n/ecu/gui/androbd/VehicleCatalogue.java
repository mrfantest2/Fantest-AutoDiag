package com.fr3ts0n.ecu.gui.androbd;
import java.io.*;
import java.util.*;
/** Offline model-name index. Catalogue presence never enables diagnostics. */
public final class VehicleCatalogue {
 private final Map<String,SortedSet<String>> entries=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
 public VehicleCatalogue(Reader input)throws IOException{
  BufferedReader reader=new BufferedReader(input);String line;int count=0;
  while((line=reader.readLine())!=null){
   if(++count>30000)throw new IOException("Catalogue exceeds row limit");
   if(line.startsWith("#")||line.trim().isEmpty())continue;
   String[] fields=line.split("\t",-1);
   if(fields.length!=3||fields[0].isBlank()||fields[1].isBlank()||!fields[2].startsWith("https://vpic.nhtsa.dot.gov/"))throw new IOException("Invalid catalogue row "+count);
   entries.computeIfAbsent(fields[0],key->new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(fields[1]);
  }
 }
 public String[] models(String make){SortedSet<String> values=entries.get(make);return values==null?new String[0]:values.toArray(new String[0]);}
 public int size(){return entries.values().stream().mapToInt(Set::size).sum();}
}
