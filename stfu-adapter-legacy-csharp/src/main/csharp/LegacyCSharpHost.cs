// The host of Legacy C# Support (DEC X12, Q358, Q369; CS4 P2): a .NET Framework 4.8 console program, C# 5, built
// with the csc.exe of .NET Framework. It runs C# scripts with the Roslyn DLLs of the user's own old stfu installation
// and talks to stfu-ok over standard input and output, one line per message, every text as Base64 of UTF-8 (CS4 P7).
using System;
using System.IO;
using System.Reflection;
using System.Text;

namespace StfuOk.LegacyCSharp
{
    public static class Host
    {
        private const string Scripting = "Microsoft.CodeAnalysis.CSharp.Scripting.dll";

        private static TextWriter output;
        private static string lib;

        public static int Main(string[] args)
        {
            output = new StreamWriter(Console.OpenStandardOutput(), new UTF8Encoding(false));
            output.NewLine = "\n";
            ((StreamWriter) output).AutoFlush = true;
            var input = new StreamReader(Console.OpenStandardInput(), new UTF8Encoding(false));
            lib = Path.Combine(args[1], "lib");
            AppDomain.CurrentDomain.AssemblyResolve += FromLib;
            string line;
            while ((line = input.ReadLine()) != null)
            {
                if (line == "START")
                {
                    string failure = LoadRoslyn();
                    if (failure != null)
                    {
                        Answer("FAILED", failure);
                        return 1;
                    }
                    Answer("READY");
                }
            }
            return 0;
        }

        /// The old app found its DLLs through a probing path and binding redirects; the host answers by simple name
        /// from lib (analysis/17 section 6).
        private static Assembly FromLib(object sender, ResolveEventArgs e)
        {
            string file = Path.Combine(lib, new AssemblyName(e.Name).Name + ".dll");
            return File.Exists(file) ? Assembly.LoadFrom(file) : null;
        }

        /// Loads Roslyn's scripting from lib; gives the reason when that fails, else null.
        private static string LoadRoslyn()
        {
            string file = Path.Combine(lib, Scripting);
            if (!File.Exists(file)) return "missing " + file;
            try
            {
                Assembly.LoadFrom(file).GetType("Microsoft.CodeAnalysis.CSharp.Scripting.CSharpScript", true);
                return null;
            }
            catch (Exception e)
            {
                return Scripting + ": " + e.Message;
            }
        }

        private static void Answer(string word, params string[] texts)
        {
            var line = new StringBuilder(word);
            foreach (string text in texts) line.Append(' ').Append(Convert.ToBase64String(Encoding.UTF8.GetBytes(text)));
            output.WriteLine(line.ToString());
        }
    }
}
