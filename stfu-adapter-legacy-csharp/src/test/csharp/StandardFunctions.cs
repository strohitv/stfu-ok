// A stand-in for the old STFU.Lib.Youtube.Automation.dll in the host's tests (CS4 P4, P6): the shape of the old
// StandardFunctions (analysis/17 1.2) with texts of our own; nothing of the old app's code.
namespace STFU.Lib.Youtube.Automation.Programming
{
    public static class StandardFunctions
    {
        public static string[] GlobalFunctions
        {
            get
            {
                return new[]
                {
                    "using System;\nusing System.Text;",
                    "string Twice(string text) { return text + text; }",
                };
            }
        }
    }
}
