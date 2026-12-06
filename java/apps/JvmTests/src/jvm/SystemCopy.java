/*
  This file is part of JOP, the Java Optimized Processor
    see <http://www.jopdesign.com/>

  Copyright (C) 2001-2008, Martin Schoeberl (martin@jopdesign.com)

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  (at your option) any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <http://www.gnu.org/licenses/>.
*/

package jvm;
import java.lang.*;

public class SystemCopy extends TestCase
{
	public String toString ()
	{
		return "SystemCopy";
	}
	public boolean test ()
	{
		boolean bOk = true;
		bOk = bOk && testCopy ();
		// Both run whatever the other says, so a failure names every case.
		bOk = testLong () && bOk;
		bOk = testDouble () && bOk;
		return bOk;
	}

	// Item 194: a long[]/double[] element is two words. Every value has
	// different high and low 32-bit words, so a copy that moves single words
	// or starts on the wrong word cannot match by accident.
	private static long lv(int i)
	{
		return ((long) (0x1100 + i) << 32) | (0x7700 + i);
	}
	private static double dv(int i)
	{
		return (double) (i * 7) + 0.1;	// 0.1: a non-zero low word
	}

	private static final int N = 100;	// over System.COPY_CHUNK (64)

	private static boolean fail (String what, int i)
	{
		System.out.print("SystemCopy: ");
		System.out.print(what);
		System.out.print(" wrong at ");
		System.out.println(i);
		return false;
	}

	private boolean testLong ()
	{
		long[] a = new long[N];
		long[] b = new long[N];
		boolean ok = true;	// every case runs, so a failure names each one
		int i;
		for (i=0;i<N;++i) a[i] = lv(i);

		// whole array, longer than one chunk
		System.arraycopy (a,0,b,0,N);
		for (i=0;i<N;++i) if (b[i] != lv(i)) { ok = fail("long whole", i); break; }

		// odd source and destination offsets
		b = new long[10];
		System.arraycopy (a,3,b,1,5);
		for (i=0;i<10;++i)
			if (b[i] != ((i>=1 && i<6) ? lv(i+2) : 0L)) { ok = fail("long odd", i); break; }

		// overlapping move down (copied ascending), over a chunk
		System.arraycopy (a,3,a,0,N-3);
		for (i=0;i<N;++i)
			if (a[i] != (i<N-3 ? lv(i+3) : lv(i))) { ok = fail("long fwd", i); break; }

		// overlapping move up (copied descending), over a chunk
		for (i=0;i<N;++i) a[i] = lv(i);
		System.arraycopy (a,0,a,3,N-3);
		for (i=0;i<N;++i)
			if (a[i] != (i<3 ? lv(i) : lv(i-3))) { ok = fail("long bwd", i); break; }
		return ok;
	}

	private boolean testDouble ()
	{
		double[] a = new double[N];
		double[] b = new double[N];
		boolean ok = true;
		int i;
		for (i=0;i<N;++i) a[i] = dv(i);

		System.arraycopy (a,0,b,0,N);
		for (i=0;i<N;++i) if (b[i] != dv(i)) { ok = fail("double whole", i); break; }

		b = new double[10];
		System.arraycopy (a,3,b,1,5);
		for (i=0;i<10;++i)
			if (b[i] != ((i>=1 && i<6) ? dv(i+2) : 0.0)) { ok = fail("double odd", i); break; }

		System.arraycopy (a,3,a,0,N-3);
		for (i=0;i<N;++i)
			if (a[i] != (i<N-3 ? dv(i+3) : dv(i))) { ok = fail("double fwd", i); break; }

		for (i=0;i<N;++i) a[i] = dv(i);
		System.arraycopy (a,0,a,3,N-3);
		for (i=0;i<N;++i)
			if (a[i] != (i<3 ? dv(i) : dv(i-3))) { ok = fail("double bwd", i); break; }
		return ok;
	}
	private boolean compare (Object[] a,Object[] b)
	{
		for (int i=0;i<a.length&&i<b.length;++i)
			if ( a[i] != b[i] )
				return false;
		return true;
	}
	private boolean compare (int[] a,int[] b)
	{
		for (int i=0;i<a.length&&i<b.length;++i)
			if ( a[i] != b[i] )
				return false;
		return true;
	}
	private boolean testCopy ()
	{
		Object[] oSrc1;
		Object[] oSrc = { "ABC" };
		Object[] oDest = { null };
		oSrc = new Object[]  { "ABC", "BDE" };
		oSrc1 = new Object[] { oSrc[0], oSrc[1] };
		oDest = new Object[] { null, null };
		System.arraycopy (oSrc,0,oDest,0,2);
		if ( !compare (oSrc,oDest) )
			return false;
		if ( !compare (oSrc,oSrc1) )
			return false;

		int[] nSrc =  { 1,2,3,4,5 };
		int[] nDest = { 1,1,2,4,5 };
		System.arraycopy (nSrc,0,nSrc,1,2);
		if ( !compare (nSrc,nDest) )
			return false;

		nSrc = new int []  { 1,2,3,4,5 };
		nDest = new int [] { 1,2,4,5,5 };
		System.arraycopy (nSrc,3,nSrc,2,2);
		if ( !compare (nSrc,nDest) )
			return false;

		char[] cDest = new char[10];
		// that's not the right test case for the issue
		// with arraycopy type check for the char array
		// used for String constants. Using arraycopy
		// in String implementation fails as the char
		// arrays do not have their type field in String
		// constants.

		// This test case should throw an exception
		// System.arraycopy("abcde", 0, cDest, 0, 3);
		// System.out.println(cDest);
		// if (cDest[2]!='c') {
		// 	return false;
		// }

		String s = "aa";
		Object o = null;
		foo(s, o);
		return true;
	}

	void foo(Object a, Object b) {
		a = b;
	}

}
