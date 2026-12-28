// The host of Legacy C# Support (DEC X12, Q358, Q369; CS4 P2): a .NET Framework 4.8 console program, C# 5, built
// with the csc.exe of .NET Framework. It runs C# scripts with the Roslyn DLLs of the user's own old stfu installation
// and talks to stfu-ok over standard input and output, one line per message, every text as Base64 of UTF-8 (CS4 P7).
using System;
using System.Collections.Generic;
using System.IO;
using System.Reflection;
using System.Text;

namespace StfuOk.LegacyCSharp
{
    public static class Host
    {
        private const string Scripting = "Microsoft.CodeAnalysis.CSharp.Scripting.dll";
        private const string Automation = "STFU.Lib.Youtube.Automation.dll";
        private const string RoslynVersion = "1.3.1.0";

        /// The four Roslyn DLLs of version 1.3.1.0 (analysis/17 1.1).
        private static readonly string[] Roslyn =
        {
            "Microsoft.CodeAnalysis.dll", "Microsoft.CodeAnalysis.CSharp.dll", "Microsoft.CodeAnalysis.Scripting.dll", Scripting,
        };

        private static TextWriter output;
        private static string lib;
        private static MethodInfo runAsync;

        /// ScriptOptions with the referenced assemblies, for every run after the constants (analysis/17 1.2 step 4).
        private static object options;

        /// The script state of the session: every run continues it (one state per video, analysis/17 1.2).
        private static object state;

        public static int Main(string[] args)
        {
            output = new StreamWriter(Console.OpenStandardOutput(), new UTF8Encoding(false));
            output.NewLine = "\n";
            ((StreamWriter) output).AutoFlush = true;
            // A script's Console.WriteLine must not reach the protocol (CS4 P9).
            Console.SetOut(Console.Error);
            var input = new StreamReader(Console.OpenStandardInput(), new UTF8Encoding(false));
            lib = Path.Combine(args[1], "lib");
            AppDomain.CurrentDomain.AssemblyResolve += FromLib;
            if (args[0] == "check") return Check();
            var constants = new List<string>();
            var assemblies = new List<string>();
            string line;
            while ((line = input.ReadLine()) != null)
            {
                if (line.StartsWith("CONSTANT "))
                {
                    string[] words = line.Split(' ');
                    constants.Add(Constant(Decode(words[1]), Decode(words[2])));
                }
                else if (line.StartsWith("ASSEMBLY "))
                {
                    assemblies.Add(Decode(line.Substring(9)));
                }
                else if (line == "START")
                {
                    string failure = LoadRoslyn() ?? Prepare(constants) ?? Reference(assemblies);
                    if (failure != null)
                    {
                        Answer("FAILED", failure);
                        return 1;
                    }
                    Answer("READY");
                }
                else if (line.StartsWith("RUN "))
                {
                    Run(Decode(line.Substring(4)));
                }
            }
            return 0;
        }

        /// CS4 P10: the requirements the host can see, as one line: MET or MISSING with the first one not met.
        private static int Check()
        {
            foreach (string dll in Roslyn)
            {
                string file = Path.Combine(lib, dll);
                string version;
                try
                {
                    version = AssemblyName.GetAssemblyName(file).Version.ToString();
                }
                catch (Exception e)
                {
                    return Missing("ROSLYN", dll + ": " + e.Message);
                }
                if (version != RoslynVersion) return Missing("ROSLYN", dll + " has the version " + version + ", not " + RoslynVersion);
            }
            string failure = LoadRoslyn();
            if (failure != null) return Missing("ROSLYN", failure);
            try
            {
                StandardFunctions();
            }
            catch (Exception e)
            {
                return Missing("STANDARD_FUNCTIONS", Automation + ": " + Unwrap(e).Message);
            }
            try
            {
                string two = ReturnText(Continue("1 + 1", null));
                if (two != "2") return Missing("DOTNET", "1 + 1 gave " + two);
            }
            catch (Exception e)
            {
                return Missing("DOTNET", Unwrap(e).Message);
            }
            output.WriteLine("MET");
            return 0;
        }

        private static int Missing(string requirement, string text)
        {
            output.WriteLine("MISSING " + requirement + " " + Convert.ToBase64String(Encoding.UTF8.GetBytes(text)));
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
                Type script = Assembly.LoadFrom(file).GetType("Microsoft.CodeAnalysis.CSharp.Scripting.CSharpScript", true);
                runAsync = Find(script, "RunAsync", BindingFlags.Static);
                return null;
            }
            catch (Exception e)
            {
                return Scripting + ": " + e.Message;
            }
        }

        /// The old app's constant line (analysis/17 1.2); a quote is doubled, which the old app did not do (CS4 P8).
        private static string Constant(string name, string value)
        {
            return "const string " + name + " = @\"" + value.Replace("\"", "\"\"") + "\";";
        }

        /// Starts the state in the old order (analysis/17 1.2): the standard functions, then the constants; gives the
        /// reason when that fails, else null.
        private static string Prepare(List<string> constants)
        {
            string[] functions;
            try
            {
                functions = StandardFunctions();
            }
            catch (Exception e)
            {
                return Automation + ": " + Unwrap(e).Message;
            }
            try
            {
                foreach (string part in functions) state = Continue(part, null);
                foreach (string constant in constants) state = Continue(constant, null);
                return null;
            }
            catch (Exception e)
            {
                return "standard functions and constants: " + Unwrap(e).Message;
            }
        }

        /// The parts of StandardFunctions.GlobalFunctions in the user's own DLL, read at run time (DEC Q357).
        private static string[] StandardFunctions()
        {
            Type type = Assembly.LoadFrom(Path.Combine(lib, Automation))
                .GetType("STFU.Lib.Youtube.Automation.Programming.StandardFunctions", true);
            PropertyInfo property = type.GetProperty("GlobalFunctions", BindingFlags.Public | BindingFlags.Static);
            if (property == null) throw new MissingMemberException(type.FullName, "GlobalFunctions");
            return (string[]) property.GetValue(null, null);
        }

        /// Runs [code] and answers its value or its error; after an error the state stays as it was (DEC Q364 a).
        private static void Run(string code)
        {
            try
            {
                state = Continue(code, options);
                Answer("VALUE", ReturnText(state));
            }
            catch (Exception e)
            {
                Exception error = Unwrap(e);
                if (error.GetType().FullName == "Microsoft.CodeAnalysis.Scripting.CompilationErrorException")
                {
                    Answer("COMPILE_ERROR", error.Message);
                }
                else
                {
                    Answer("RUNTIME_ERROR", error.GetType().FullName + ": " + error.Message);
                }
            }
        }

        /// The script's own exception inside the reflection and task wrappers.
        private static Exception Unwrap(Exception e)
        {
            while ((e is TargetInvocationException || e is AggregateException) && e.InnerException != null) e = e.InnerException;
            return e;
        }

        /// The state after [code] with [scriptOptions] (null for the defaults): the first code starts it, later code
        /// continues it.
        private static object Continue(string code, object scriptOptions)
        {
            return state == null
                ? Call(runAsync, null, code, scriptOptions)
                : Call(Find(state.GetType(), "ContinueWithAsync", BindingFlags.Instance), state, code, scriptOptions);
        }

        /// The options with every entry of [assemblies] that loads; each one that does not gives a WARNING and the
        /// session goes on, as the old app only logged it (CS4 P8). Gives null; it does not fail.
        private static string Reference(List<string> assemblies)
        {
            Type type = runAsync.DeclaringType.Assembly.GetType("Microsoft.CodeAnalysis.Scripting.ScriptOptions", false)
                ?? Assembly.LoadFrom(Path.Combine(lib, "Microsoft.CodeAnalysis.Scripting.dll")).GetType("Microsoft.CodeAnalysis.Scripting.ScriptOptions", true);
            object current = type.GetProperty("Default", BindingFlags.Public | BindingFlags.Static).GetValue(null, null);
            MethodInfo add = type.GetMethod("AddReferences", new[] { typeof(Assembly[]) });
            var loaded = new List<Assembly>();
            foreach (string entry in assemblies)
            {
                Assembly assembly = Load(entry);
                if (assembly == null) Answer("WARNING", entry);
                else loaded.Add(assembly);
            }
            options = add.Invoke(current, new object[] { loaded.ToArray() });
            return null;
        }

        /// The old app's three ways (analysis/17 1.2 step 1): a file path, a name, then the GAC by a partial name.
        private static Assembly Load(string entry)
        {
            try
            {
                if (File.Exists(entry)) return Assembly.LoadFrom(entry);
            }
            catch (Exception)
            {
            }
            try
            {
                return Assembly.Load(entry);
            }
            catch (Exception)
            {
            }
            try
            {
#pragma warning disable 618
                return Assembly.LoadWithPartialName(entry);
#pragma warning restore 618
            }
            catch (Exception)
            {
                return null;
            }
        }

        /// The public, non-generic method [name] whose first parameter is the code (Roslyn is called by reflection, Q369).
        private static MethodInfo Find(Type type, string name, BindingFlags kind)
        {
            foreach (MethodInfo method in type.GetMethods(BindingFlags.Public | kind))
            {
                ParameterInfo[] parameters = method.GetParameters();
                if (method.Name == name && !method.IsGenericMethodDefinition && parameters.Length > 0 && parameters[0].ParameterType == typeof(string))
                {
                    return method;
                }
            }
            throw new MissingMethodException(type.FullName, name);
        }

        /// Calls [method] with [code], [scriptOptions] where it takes options, and the defaults of its other parameters, and waits for the state it gives.
        private static object Call(MethodInfo method, object target, string code, object scriptOptions)
        {
            ParameterInfo[] parameters = method.GetParameters();
            var values = new object[parameters.Length];
            values[0] = code;
            for (int i = 1; i < parameters.Length; i++)
            {
                Type type = parameters[i].ParameterType;
                if (scriptOptions != null && type.IsInstanceOfType(scriptOptions))
                {
                    values[i] = scriptOptions;
                    continue;
                }
                values[i] = parameters[i].HasDefaultValue && parameters[i].DefaultValue != null
                    ? parameters[i].DefaultValue
                    : (type.IsValueType ? Activator.CreateInstance(type) : null);
            }
            object task = method.Invoke(target, values);
            return task.GetType().GetProperty("Result").GetValue(task, null);
        }

        /// The value's ToString(), "" for a statement or null. ScriptState<T>.ReturnValue hides ScriptState.ReturnValue,
        /// so the most derived one is taken (analysis/17 section 6).
        private static string ReturnText(object state)
        {
            PropertyInfo property = state.GetType().GetProperty("ReturnValue", BindingFlags.Public | BindingFlags.Instance | BindingFlags.DeclaredOnly);
            object value = property.GetValue(state, null);
            return value == null ? "" : value.ToString();
        }

        private static string Decode(string text)
        {
            return Encoding.UTF8.GetString(Convert.FromBase64String(text));
        }

        private static void Answer(string word, params string[] texts)
        {
            var line = new StringBuilder(word);
            foreach (string text in texts) line.Append(' ').Append(Convert.ToBase64String(Encoding.UTF8.GetBytes(text)));
            output.WriteLine(line.ToString());
        }
    }
}
